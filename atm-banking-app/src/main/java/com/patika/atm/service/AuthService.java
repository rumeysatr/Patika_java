package com.patika.atm.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.Admin;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.exception.DuplicateResourceException;
import com.patika.atm.exception.ErrorCode;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.command.RegisterCommand;
import com.patika.atm.service.event.CustomerRegisteredEvent;
import com.patika.atm.service.result.LoginOutcome;

/**
 * Registration and login-attempt rules. Passwords are hashed with BCrypt before storage;
 * a customer is blocked after three failed login attempts.
 */
@Service
public class AuthService {

    public static final int MAX_LOGIN_ATTEMPTS = 3;

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final CustomerRepository customerRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public AuthService(CustomerRepository customerRepository,
                       AdminRepository adminRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService,
                       ApplicationEventPublisher eventPublisher) {
        this.customerRepository = customerRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Customer register(RegisterCommand command, String ipAddress) {
        String username = normalize(command.username());
        String email = normalize(command.email());

        if (customerRepository.existsByUsernameIgnoreCase(username)
                || adminRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (customerRepository.existsByEmailIgnoreCase(email)
                || adminRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Bu e-posta adresi zaten kayıtlı.");
        }

        Admin bankAdmin = adminRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "Sistemde banka yöneticisi tanımlı değil."));

        Customer customer = Customer.builder()
                .username(username)
                .fullName(command.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(command.rawPassword()))
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(bankAdmin)
                .build();

        Customer saved = customerRepository.save(customer);
        auditService.recordRegistration(saved, ipAddress);
        eventPublisher.publishEvent(new CustomerRegisteredEvent(
                saved.getId(), saved.getUsername(), saved.getFullName(), saved.getEmail(), saved.getCreatedAt()));
        log.info("Customer registered: id={}, username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    /**
     * Increments the failed attempt counter for a customer and blocks the account on the
     * third failure. Returns an empty outcome for unknown usernames.
     */
    @Transactional
    public LoginOutcome recordFailedLogin(String username, String ipAddress) {
        if (username == null || username.isBlank()) {
            return new LoginOutcome(null, false);
        }
        Optional<Customer> maybeCustomer = customerRepository.findByUsernameForUpdate(normalize(username));
        if (maybeCustomer.isEmpty()) {
            return new LoginOutcome(null, false);
        }

        Customer customer = maybeCustomer.get();
        if (customer.getStatus() == AccountStatus.BLOCKED) {
            return new LoginOutcome(0, true);
        }

        int attempts = customer.getFailedLoginAttempts() + 1;
        customer.setFailedLoginAttempts(attempts);

        if (attempts >= MAX_LOGIN_ATTEMPTS) {
            customer.setStatus(AccountStatus.BLOCKED);
            customerRepository.save(customer);
            auditService.recordLoginBlocked(customer, ipAddress);
            log.warn("Customer blocked after {} failed logins: username={}", attempts, customer.getUsername());
            return new LoginOutcome(0, true);
        }

        customerRepository.save(customer);
        auditService.recordLoginFailed(customer, attempts, ipAddress);
        log.warn("Failed login for {}: attempt {}/{}", customer.getUsername(), attempts, MAX_LOGIN_ATTEMPTS);
        return new LoginOutcome(MAX_LOGIN_ATTEMPTS - attempts, false);
    }

    @Transactional
    public void recordSuccessfulLogin(String username, String ipAddress) {
        String normalized = normalize(username);

        Optional<Customer> maybeCustomer = customerRepository.findByUsernameForUpdate(normalized);
        if (maybeCustomer.isPresent()) {
            Customer customer = maybeCustomer.get();
            customer.setFailedLoginAttempts(0);
            customer.setLastLoginAt(LocalDateTime.now());
            customer.setLastLoginIp(ipAddress);
            customerRepository.save(customer);
            auditService.recordLoginSuccess(customer, ipAddress);
            log.info("Customer login: username={}", customer.getUsername());
            return;
        }

        Optional<Admin> maybeAdmin = adminRepository.findByUsernameIgnoreCase(normalized);
        if (maybeAdmin.isPresent()) {
            auditService.recordAdminLogin(maybeAdmin.get(), ipAddress);
            log.info("Admin login: username={}", maybeAdmin.get().getUsername());
            return;
        }
        log.warn("Successful authentication for unknown principal: {}", username);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
