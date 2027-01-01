package com.patika.jobfinder.service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.Admin;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.exception.DuplicateResourceException;
import com.patika.jobfinder.exception.ErrorCode;
import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;
import com.patika.jobfinder.service.command.RegisterCommand;
import com.patika.jobfinder.service.event.JobSeekerRegisteredEvent;
import com.patika.jobfinder.service.result.LoginOutcome;

/**
 * Registration and login-attempt rules. Passwords are hashed with BCrypt before storage;
 * a job seeker account is blocked after three failed login attempts.
 */
@Service
public class AuthService {

    public static final int MAX_LOGIN_ATTEMPTS = 3;

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final JobSeekerRepository jobSeekerRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(JobSeekerRepository jobSeekerRepository,
                       AdminRepository adminRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService,
                       ApplicationEventPublisher eventPublisher) {
        this.jobSeekerRepository = jobSeekerRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public JobSeeker register(RegisterCommand command, String ipAddress) {
        String username = normalize(command.username());
        String email = normalize(command.email());

        if (jobSeekerRepository.existsByUsernameIgnoreCase(username)
                || adminRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (jobSeekerRepository.existsByEmailIgnoreCase(email)
                || adminRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }

        Admin company = adminRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Sistemde şirket hesabı tanımlı değil."));

        JobSeeker seeker = JobSeeker.builder()
                .username(username)
                .firstName(command.firstName().trim())
                .lastName(command.lastName().trim())
                .email(email)
                .phone(command.phone().trim())
                .city(command.city())
                .field(command.field())
                .experienceYears(command.experienceYears())
                .educationLevel(command.educationLevel())
                .militaryStatus(command.militaryStatus())
                .skills(trimToNull(command.skills()))
                .workExperience(trimToNull(command.workExperience()))
                .about(trimToNull(command.about()))
                .passwordHash(passwordEncoder.encode(command.rawPassword()))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(company)
                .build();

        JobSeeker saved = jobSeekerRepository.save(seeker);
        auditService.recordRegistration(saved, ipAddress);
        eventPublisher.publishEvent(new JobSeekerRegisteredEvent(
                saved.getCreatedAt(),
                saved.getId(),
                saved.getUsername(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getEmail(),
                saved.getPhone(),
                saved.getCity(),
                saved.getField(),
                saved.getExperienceYears(),
                saved.getEducationLevel(),
                saved.getMilitaryStatus(),
                saved.getAccountStatus()));
        log.info("Job seeker registered: id={}, username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    /**
     * Increments the failed attempt counter for a job seeker and blocks the account on the
     * third failure. Returns an empty outcome for unknown usernames.
     */
    @Transactional
    public LoginOutcome recordFailedLogin(String username, String ipAddress) {
        if (username == null || username.isBlank()) {
            return new LoginOutcome(null, false);
        }
        Optional<JobSeeker> maybeSeeker = jobSeekerRepository.findByUsernameForUpdate(normalize(username));
        if (maybeSeeker.isEmpty()) {
            return new LoginOutcome(null, false);
        }

        JobSeeker seeker = maybeSeeker.get();
        if (seeker.getAccountStatus() == AccountStatus.BLOCKED) {
            return new LoginOutcome(0, true);
        }

        int attempts = seeker.getFailedLoginAttempts() + 1;
        seeker.setFailedLoginAttempts(attempts);

        if (attempts >= MAX_LOGIN_ATTEMPTS) {
            seeker.setAccountStatus(AccountStatus.BLOCKED);
            jobSeekerRepository.save(seeker);
            auditService.recordLoginBlocked(seeker, ipAddress);
            log.warn("Job seeker blocked after {} failed logins: username={}", attempts, seeker.getUsername());
            return new LoginOutcome(0, true);
        }

        jobSeekerRepository.save(seeker);
        auditService.recordLoginFailed(seeker, attempts, ipAddress);
        log.warn("Failed login for {}: attempt {}/{}", seeker.getUsername(), attempts, MAX_LOGIN_ATTEMPTS);
        return new LoginOutcome(MAX_LOGIN_ATTEMPTS - attempts, false);
    }

    @Transactional
    public void recordSuccessfulLogin(String username, String ipAddress) {
        String normalized = normalize(username);

        Optional<JobSeeker> maybeSeeker = jobSeekerRepository.findByUsernameForUpdate(normalized);
        if (maybeSeeker.isPresent()) {
            JobSeeker seeker = maybeSeeker.get();
            seeker.setFailedLoginAttempts(0);
            seeker.setLastLoginAt(LocalDateTime.now());
            seeker.setLastLoginIp(ipAddress);
            jobSeekerRepository.save(seeker);
            auditService.recordLoginSuccess(seeker, ipAddress);
            log.info("Job seeker login: username={}", seeker.getUsername());
            return;
        }

        Optional<Admin> maybeAdmin = adminRepository.findByUsernameIgnoreCase(normalized);
        if (maybeAdmin.isPresent()) {
            auditService.recordAdminLogin(maybeAdmin.get(), ipAddress);
            log.info("Company admin login: username={}", maybeAdmin.get().getUsername());
            return;
        }
        log.warn("Successful authentication for unknown principal: {}", username);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
