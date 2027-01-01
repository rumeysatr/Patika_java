package com.patika.atm.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.Admin;
import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.AuditEventRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.CustomerFileRecord;
import com.patika.atm.service.FileStorageService;
import com.patika.atm.service.TransactionFileRecord;

/**
 * Creates demo accounts, sample transactions and login history on an empty database so
 * the UI is immediately explorable. Disable with {@code app.seed.enabled=false}.
 *
 * <p>Demo credentials (documented in README): admin / Admin123!, customers / Customer123!</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final String DEMO_CUSTOMER_PASSWORD = "Customer123!";
    private static final String DEMO_ADMIN_PASSWORD = "Admin123!";

    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;
    private final AccountTransactionRepository transactionRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public DataInitializer(AdminRepository adminRepository,
                           CustomerRepository customerRepository,
                           AccountTransactionRepository transactionRepository,
                           AuditEventRepository auditEventRepository,
                           PasswordEncoder passwordEncoder,
                           FileStorageService fileStorageService) {
        this.adminRepository = adminRepository;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminRepository.count() > 0 || customerRepository.count() > 0) {
            log.info("Database already contains data; demo seed skipped.");
            return;
        }

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("PatikaBank Yöneticisi")
                .email("admin@patikabank.local")
                .passwordHash(passwordEncoder.encode(DEMO_ADMIN_PASSWORD))
                .enabled(true)
                .build());

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tenDaysAgo = now.minusDays(10);

        Customer ayse = customerRepository.save(Customer.builder()
                .username("ayse")
                .fullName("Ayşe Yılmaz")
                .email("ayse.yilmaz@example.com")
                .passwordHash(passwordEncoder.encode(DEMO_CUSTOMER_PASSWORD))
                .balance(new BigDecimal("14500.00"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .createdAt(tenDaysAgo)
                .build());

        Customer mehmet = customerRepository.save(Customer.builder()
                .username("mehmet")
                .fullName("Mehmet Demir")
                .email("mehmet.demir@example.com")
                .passwordHash(passwordEncoder.encode(DEMO_CUSTOMER_PASSWORD))
                .balance(new BigDecimal("3750.50"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .createdAt(tenDaysAgo.plusHours(1))
                .build());

        Customer zeynep = customerRepository.save(Customer.builder()
                .username("zeynep")
                .fullName("Zeynep Kaya")
                .email("zeynep.kaya@example.com")
                .passwordHash(passwordEncoder.encode(DEMO_CUSTOMER_PASSWORD))
                .balance(new BigDecimal("46700.00"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .createdAt(tenDaysAgo.plusHours(2))
                .build());

        seedRegistrationAudit(ayse, tenDaysAgo);
        seedRegistrationAudit(mehmet, tenDaysAgo.plusHours(1));
        seedRegistrationAudit(zeynep, tenDaysAgo.plusHours(2));

        appendCustomerFile(ayse);
        appendCustomerFile(mehmet);
        appendCustomerFile(zeynep);

        // Sample transaction history. The running balances match the final customer balances.
        seedTransaction(zeynep, null, TransactionType.DEPOSIT, "50000.00", "50000.00", null,
                "TRX-SEED-0001", "Maaş yatırma", daysAgoAt(6, 10, 5));
        seedTransaction(ayse, null, TransactionType.DEPOSIT, "10000.00", "10000.00", null,
                "TRX-SEED-0002", "Birikim yatırma", daysAgoAt(5, 9, 30));
        seedTransaction(mehmet, null, TransactionType.DEPOSIT, "5000.00", "5000.00", null,
                "TRX-SEED-0003", "Nakit yatırma", daysAgoAt(4, 16, 45));
        seedTransaction(ayse, null, TransactionType.DEPOSIT, "2500.00", "12500.00", null,
                "TRX-SEED-0004", "Ek yatırım", daysAgoAt(3, 14, 15));
        seedTransaction(zeynep, null, TransactionType.WITHDRAW, "1800.00", "48200.00", null,
                "TRX-SEED-0005", "Nakit çekme", daysAgoAt(2, 9, 20));
        seedTransaction(zeynep, ayse, TransactionType.TRANSFER, "2000.00", "46200.00", "14500.00",
                "TRX-SEED-0006", "Kira paylaşımı", daysAgoAt(2, 11, 5));
        seedTransaction(mehmet, null, TransactionType.WITHDRAW, "1249.50", "3750.50", null,
                "TRX-SEED-0007", "Fatura ödemesi", daysAgoAt(1, 18, 10));

        // One transaction today, so the admin dashboard has a non-empty "today" summary.
        LocalDateTime todayDeposit = now.minusMinutes(50);
        if (todayDeposit.toLocalDate().isBefore(LocalDate.now())) {
            todayDeposit = LocalDate.now().atStartOfDay().plusMinutes(1);
        }
        seedTransaction(zeynep, null, TransactionType.DEPOSIT, "500.00", "46700.00", null,
                "TRX-SEED-0008", "Günlük yatırım", todayDeposit);

        // Login history: two customers signed in today, one yesterday.
        LocalDateTime ayseLogin = now.minusMinutes(95);
        LocalDateTime zeynepLogin = now.minusMinutes(35);
        LocalDateTime mehmetLogin = daysAgoAt(1, 20, 15);

        ayse.setLastLoginAt(ayseLogin);
        ayse.setLastLoginIp("192.168.1.24");
        customerRepository.save(ayse);

        zeynep.setLastLoginAt(zeynepLogin);
        zeynep.setLastLoginIp("192.168.1.31");
        customerRepository.save(zeynep);

        mehmet.setLastLoginAt(mehmetLogin);
        mehmet.setLastLoginIp("192.168.1.42");
        customerRepository.save(mehmet);

        seedLoginAudit(ayse, ayseLogin, "192.168.1.24");
        seedLoginAudit(zeynep, zeynepLogin, "192.168.1.31");
        seedLoginAudit(mehmet, mehmetLogin, "192.168.1.42");

        log.info("Demo data seeded: 1 admin, 3 customers, 8 transactions, login history.");
        log.info("Demo accounts created: admin (ADMIN); ayse, mehmet, zeynep (CUSTOMER). "
                + "See README for the demo credentials.");
    }

    private LocalDateTime daysAgoAt(int daysAgo, int hour, int minute) {
        return LocalDate.now().minusDays(daysAgo).atTime(hour, minute);
    }

    private void seedRegistrationAudit(Customer customer, LocalDateTime createdAt) {
        saveAudit(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message("Yeni müşteri kaydı: " + customer.getUsername())
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
    }

    private void seedLoginAudit(Customer customer, LocalDateTime createdAt, String ipAddress) {
        saveAudit(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message("Müşteri sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .createdAt(createdAt)
                .build());
    }

    private void seedTransaction(Customer source,
                                 Customer target,
                                 TransactionType type,
                                 String amount,
                                 String sourceBalanceAfter,
                                 String targetBalanceAfter,
                                 String referenceNo,
                                 String description,
                                 LocalDateTime createdAt) {
        BigDecimal amountValue = new BigDecimal(amount);
        AccountTransaction transaction = transactionRepository.save(AccountTransaction.builder()
                .referenceNo(referenceNo)
                .type(type)
                .status(TransactionStatus.SUCCESS)
                .amount(amountValue)
                .sourceBalanceAfter(new BigDecimal(sourceBalanceAfter))
                .targetBalanceAfter(targetBalanceAfter == null ? null : new BigDecimal(targetBalanceAfter))
                .sourceCustomer(source)
                .targetCustomer(target)
                .description(description)
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());

        fileStorageService.appendTransactionRecord(new TransactionFileRecord(
                transaction.getCreatedAt(),
                transaction.getReferenceNo(),
                transaction.getType().name(),
                transaction.getStatus().name(),
                transaction.getAmount(),
                source.getUsername(),
                target != null ? target.getUsername() : "",
                transaction.getSourceBalanceAfter(),
                transaction.getTargetBalanceAfter(),
                transaction.getDescription()));

        AuditEventType auditType = switch (type) {
            case DEPOSIT -> AuditEventType.DEPOSIT_SUCCESS;
            case WITHDRAW -> AuditEventType.WITHDRAW_SUCCESS;
            case TRANSFER -> AuditEventType.TRANSFER_SUCCESS;
        };
        String message = "Demo işlem: " + type.getLabel() + " " + amount + " TL";
        if (target != null) {
            message += " (" + source.getUsername() + " → " + target.getUsername() + ")";
        }
        saveAudit(AuditEvent.builder()
                .type(auditType)
                .actorUsername(source.getUsername())
                .customer(source)
                .amount(amountValue)
                .referenceNo(transaction.getReferenceNo())
                .message(message)
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
    }

    private void appendCustomerFile(Customer customer) {
        fileStorageService.appendCustomerRecord(new CustomerFileRecord(
                customer.getCreatedAt(),
                customer.getId(),
                customer.getUsername(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getStatus().name(),
                customer.getBalance()));
    }

    private void saveAudit(AuditEvent event) {
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} customerId={} amount={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getCustomer() != null ? saved.getCustomer().getId() : "-",
                saved.getAmount() != null ? saved.getAmount().toPlainString() : "-",
                saved.getReferenceNo() != null ? saved.getReferenceNo() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
    }
}
