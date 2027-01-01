package com.patika.onlinecv.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.exception.DuplicateResourceException;
import com.patika.onlinecv.exception.ErrorCode;
import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.service.command.RegisterCommand;
import com.patika.onlinecv.service.event.CvUserRegisteredEvent;
import com.patika.onlinecv.service.result.LoginOutcome;

/**
 * Registration and login-attempt rules. Passwords are hashed with BCrypt before storage;
 * a user account is blocked after three failed login attempts. KVKK consent and the computed
 * retention date are stored on registration.
 */
@Service
public class AuthService {

    public static final int MAX_LOGIN_ATTEMPTS = 3;

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final CvUserRepository cvUserRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(CvUserRepository cvUserRepository,
                       AdminRepository adminRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService,
                       ApplicationEventPublisher eventPublisher) {
        this.cvUserRepository = cvUserRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CvUser register(RegisterCommand command, String ipAddress) {
        if (!command.kvkkConsent()) {
            throw new BusinessException(ErrorCode.KVKK_CONSENT_REQUIRED,
                    "KVKK aydınlatma metnini onaylamadan kayıt olamazsınız.");
        }
        String username = normalize(command.username());
        String email = normalize(command.email());

        if (cvUserRepository.existsByUsernameIgnoreCase(username)
                || adminRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (cvUserRepository.existsByEmailIgnoreCase(email)
                || adminRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }

        Admin hrAdmin = adminRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Sistemde insan kaynakları yöneticisi tanımlı değil."));

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        CvUser user = CvUser.builder()
                .username(username)
                .firstName(command.firstName().trim())
                .lastName(command.lastName().trim())
                .email(email)
                .phone(command.phone().trim())
                .city(command.city())
                .field(command.field())
                .headline(trimToNull(command.headline()))
                .experienceYears(command.experienceYears())
                .educationLevel(command.educationLevel())
                .schoolName(trimToNull(command.schoolName()))
                .departmentName(trimToNull(command.departmentName()))
                .graduationYear(command.graduationYear())
                .militaryStatus(command.militaryStatus())
                .skills(trimToNull(command.skills()))
                .languages(trimToNull(command.languages()))
                .certificates(trimToNull(command.certificates()))
                .workExperience(trimToNull(command.workExperience()))
                .summary(trimToNull(command.summary()))
                .passwordHash(passwordEncoder.encode(command.rawPassword()))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .kvkkConsent(true)
                .consentAt(now)
                .retentionPeriod(command.retentionPeriod())
                .cvRetentionUntil(command.retentionPeriod().calculateUntil(today))
                .cvUpdatedAt(now)
                .admin(hrAdmin)
                .build();

        CvUser saved = cvUserRepository.save(user);
        auditService.recordRegistration(saved, ipAddress);
        eventPublisher.publishEvent(new CvUserRegisteredEvent(
                saved.getCreatedAt(),
                saved.getId(),
                saved.getUsername(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getEmail(),
                saved.getPhone(),
                saved.getCity(),
                saved.getField(),
                saved.getHeadline(),
                saved.getExperienceYears(),
                saved.getEducationLevel(),
                saved.getSchoolName(),
                saved.getMilitaryStatus(),
                saved.getRetentionPeriod(),
                saved.getCvRetentionUntil(),
                saved.isKvkkConsent(),
                saved.getAccountStatus()));
        log.info("CV user registered: id={}, username={}, retentionUntil={}",
                saved.getId(), saved.getUsername(), saved.getCvRetentionUntil());
        return saved;
    }

    /**
     * Increments the failed attempt counter for a user and blocks the account on the third
     * failure. Returns an empty outcome for unknown usernames.
     */
    @Transactional
    public LoginOutcome recordFailedLogin(String username, String ipAddress) {
        if (username == null || username.isBlank()) {
            return new LoginOutcome(null, false);
        }
        Optional<CvUser> maybeUser = cvUserRepository.findByUsernameForUpdate(normalize(username));
        if (maybeUser.isEmpty()) {
            return new LoginOutcome(null, false);
        }

        CvUser user = maybeUser.get();
        if (user.getAccountStatus() == AccountStatus.BLOCKED) {
            return new LoginOutcome(0, true);
        }

        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);

        if (attempts >= MAX_LOGIN_ATTEMPTS) {
            user.setAccountStatus(AccountStatus.BLOCKED);
            cvUserRepository.save(user);
            auditService.recordLoginBlocked(user, ipAddress);
            log.warn("CV user blocked after {} failed logins: username={}", attempts, user.getUsername());
            return new LoginOutcome(0, true);
        }

        cvUserRepository.save(user);
        auditService.recordLoginFailed(user, attempts, ipAddress);
        log.warn("Failed login for {}: attempt {}/{}", user.getUsername(), attempts, MAX_LOGIN_ATTEMPTS);
        return new LoginOutcome(MAX_LOGIN_ATTEMPTS - attempts, false);
    }

    @Transactional
    public void recordSuccessfulLogin(String username, String ipAddress) {
        String normalized = normalize(username);

        Optional<CvUser> maybeUser = cvUserRepository.findByUsernameForUpdate(normalized);
        if (maybeUser.isPresent()) {
            CvUser user = maybeUser.get();
            user.setFailedLoginAttempts(0);
            user.setLastLoginAt(LocalDateTime.now());
            user.setLastLoginIp(ipAddress);
            cvUserRepository.save(user);
            auditService.recordLoginSuccess(user, ipAddress);
            log.info("CV user login: username={}", user.getUsername());
            return;
        }

        Optional<Admin> maybeAdmin = adminRepository.findByUsernameIgnoreCase(normalized);
        if (maybeAdmin.isPresent()) {
            auditService.recordAdminLogin(maybeAdmin.get(), ipAddress);
            log.info("HR admin login: username={}", maybeAdmin.get().getUsername());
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
