package com.patika.hr.service;

import java.math.BigDecimal;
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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.DuplicateResourceException;
import com.patika.hr.exception.ErrorCode;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.service.command.RegisterCommand;
import com.patika.hr.service.event.EmployeeRegisteredEvent;
import com.patika.hr.service.result.LoginOutcome;

/**
 * Registration and login-attempt rules. Passwords are hashed with BCrypt before storage;
 * an employee account is blocked after three failed login attempts.
 */
@Service
public class AuthService {

    public static final int MAX_LOGIN_ATTEMPTS = 3;
    private static final String DEFAULT_POSITION = "Çalışan";

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final EmployeeRepository employeeRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(EmployeeRepository employeeRepository,
                       AdminRepository adminRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService,
                       ApplicationEventPublisher eventPublisher) {
        this.employeeRepository = employeeRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Employee register(RegisterCommand command, String ipAddress) {
        String username = normalize(command.username());
        String email = normalize(command.email());

        if (employeeRepository.existsByUsernameIgnoreCase(username)
                || adminRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)
                || adminRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }

        Admin hrAdmin = adminRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Sistemde insan kaynakları yöneticisi tanımlı değil."));

        String position = (command.position() == null || command.position().isBlank())
                ? DEFAULT_POSITION
                : command.position().trim();

        Employee employee = Employee.builder()
                .username(username)
                .fullName(command.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(command.rawPassword()))
                .department(command.department())
                .position(position)
                .employmentType(EmploymentType.FULL_TIME)
                .salary(BigDecimal.ZERO)
                .hireDate(LocalDate.now())
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(hrAdmin)
                .build();

        Employee saved = employeeRepository.save(employee);
        auditService.recordRegistration(saved, ipAddress);
        eventPublisher.publishEvent(new EmployeeRegisteredEvent(
                saved.getCreatedAt(),
                saved.getId(),
                saved.getUsername(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getDepartment(),
                saved.getPosition(),
                saved.getEmploymentType(),
                saved.getSalary(),
                saved.getHireDate(),
                saved.getAccountStatus()));
        log.info("Employee registered: id={}, username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    /**
     * Increments the failed attempt counter for an employee and blocks the account on the
     * third failure. Returns an empty outcome for unknown usernames.
     */
    @Transactional
    public LoginOutcome recordFailedLogin(String username, String ipAddress) {
        if (username == null || username.isBlank()) {
            return new LoginOutcome(null, false);
        }
        Optional<Employee> maybeEmployee = employeeRepository.findByUsernameForUpdate(normalize(username));
        if (maybeEmployee.isEmpty()) {
            return new LoginOutcome(null, false);
        }

        Employee employee = maybeEmployee.get();
        if (employee.getAccountStatus() == AccountStatus.BLOCKED) {
            return new LoginOutcome(0, true);
        }

        int attempts = employee.getFailedLoginAttempts() + 1;
        employee.setFailedLoginAttempts(attempts);

        if (attempts >= MAX_LOGIN_ATTEMPTS) {
            employee.setAccountStatus(AccountStatus.BLOCKED);
            employeeRepository.save(employee);
            auditService.recordLoginBlocked(employee, ipAddress);
            log.warn("Employee blocked after {} failed logins: username={}", attempts, employee.getUsername());
            return new LoginOutcome(0, true);
        }

        employeeRepository.save(employee);
        auditService.recordLoginFailed(employee, attempts, ipAddress);
        log.warn("Failed login for {}: attempt {}/{}", employee.getUsername(), attempts, MAX_LOGIN_ATTEMPTS);
        return new LoginOutcome(MAX_LOGIN_ATTEMPTS - attempts, false);
    }

    @Transactional
    public void recordSuccessfulLogin(String username, String ipAddress) {
        String normalized = normalize(username);

        Optional<Employee> maybeEmployee = employeeRepository.findByUsernameForUpdate(normalized);
        if (maybeEmployee.isPresent()) {
            Employee employee = maybeEmployee.get();
            employee.setFailedLoginAttempts(0);
            employee.setLastLoginAt(LocalDateTime.now());
            employee.setLastLoginIp(ipAddress);
            employeeRepository.save(employee);
            auditService.recordLoginSuccess(employee, ipAddress);
            log.info("Employee login: username={}", employee.getUsername());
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
}
