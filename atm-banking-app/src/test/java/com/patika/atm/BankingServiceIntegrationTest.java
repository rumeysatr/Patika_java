package com.patika.atm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.Admin;
import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.TransactionView;
import com.patika.atm.exception.DuplicateResourceException;
import com.patika.atm.exception.InsufficientFundsException;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.AuditEventRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.AuthService;
import com.patika.atm.service.BankingService;
import com.patika.atm.service.CustomerService;
import com.patika.atm.service.FileStorageService;
import com.patika.atm.service.TransactionQueryService;
import com.patika.atm.service.command.RegisterCommand;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.LoginOutcome;
import com.patika.atm.service.result.TransactionResult;

@SpringBootTest
@ActiveProfiles("test")
class BankingServiceIntegrationTest {

    @Autowired
    private BankingService bankingService;
    @Autowired
    private AuthService authService;
    @Autowired
    private CustomerService customerService;
    @Autowired
    private TransactionQueryService transactionQueryService;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private AccountTransactionRepository transactionRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private Customer ayse;
    private Customer mehmet;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        transactionRepository.deleteAll();
        customerRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "customers.csv"));
        Files.deleteIfExists(Path.of(dataDir, "transactions.csv"));

        admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test Admin")
                .email("admin@test.local")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        ayse = customerRepository.save(Customer.builder()
                .username("ayse")
                .fullName("Ayşe Yılmaz")
                .email("ayse@test.local")
                .passwordHash(passwordEncoder.encode("Customer123!"))
                .balance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());

        mehmet = customerRepository.save(Customer.builder()
                .username("mehmet")
                .fullName("Mehmet Demir")
                .email("mehmet@test.local")
                .passwordHash(passwordEncoder.encode("Customer123!"))
                .balance(new BigDecimal("200.00"))
                .status(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    @Test
    void depositIncreasesBalanceRecordsTransactionAuditAndCsv() throws IOException {
        TransactionResult result = bankingService.deposit(
                TransactionCommand.deposit(ayse.getId(), new BigDecimal("250.00"), "Maaş", "127.0.0.1"));

        assertThat(result.referenceNo()).startsWith("TRX-");
        assertThat(result.sourceBalanceAfter()).isEqualByComparingTo("1250.00");
        assertThat(result.message()).contains("₺250,00");

        Customer reloaded = customerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(reloaded.getBalance()).isEqualByComparingTo("1250.00");

        List<AccountTransaction> transactions = transactionRepository.findAll();
        assertThat(transactions).hasSize(1);
        assertThat(transactions.get(0).getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(transactions.get(0).getReferenceNo()).isEqualTo(result.referenceNo());
        assertThat(transactions.get(0).getSourceBalanceAfter()).isEqualByComparingTo("1250.00");

        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .containsExactly(AuditEventType.DEPOSIT_SUCCESS);

        String csv = Files.readString(Path.of(dataDir, "transactions.csv"));
        assertThat(csv).contains(result.referenceNo(), "DEPOSIT", "ayse", "250.00", "1250.00");
        assertThat(fileStorageService.readTransactionRecords())
                .anyMatch(line -> line.contains(result.referenceNo()));
    }

    @Test
    void withdrawalWithInsufficientFundsIsRejectedAndAudited() {
        assertThatThrownBy(() -> bankingService.withdraw(
                TransactionCommand.withdraw(ayse.getId(), new BigDecimal("5000.00"), null, "127.0.0.1")))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Yetersiz bakiye");

        Customer reloaded = customerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(reloaded.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(transactionRepository.count()).isZero();
        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .containsExactly(AuditEventType.WITHDRAW_FAILED);
    }

    @Test
    void transferMovesMoneyForBothCustomersAndShowsInBothHistories() throws IOException {
        TransactionResult result = bankingService.transfer(
                TransactionCommand.transfer(ayse.getId(), "mehmet", new BigDecimal("300.00"), "Kira", "127.0.0.1"));

        assertThat(result.hasTarget()).isTrue();
        assertThat(customerRepository.findById(ayse.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("700.00");
        assertThat(customerRepository.findById(mehmet.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("500.00");

        List<AccountTransaction> transactions = transactionRepository.findAll();
        assertThat(transactions).hasSize(1);
        AccountTransaction transaction = transactions.get(0);
        assertThat(transaction.getType()).isEqualTo(TransactionType.TRANSFER);
        assertThat(transaction.getSourceCustomer().getId()).isEqualTo(ayse.getId());
        assertThat(transaction.getTargetCustomer().getId()).isEqualTo(mehmet.getId());
        assertThat(transaction.getSourceBalanceAfter()).isEqualByComparingTo("700.00");
        assertThat(transaction.getTargetBalanceAfter()).isEqualByComparingTo("500.00");

        TransactionView senderView = transactionQueryService
                .findForCustomer(ayse.getId(), null, PageRequest.of(0, 10))
                .getContent().get(0);
        assertThat(senderView.direction()).isEqualTo("OUT");
        assertThat(senderView.signedAmount()).isEqualByComparingTo("-300.00");
        assertThat(senderView.counterparty()).isEqualTo("Mehmet Demir");
        assertThat(senderView.balanceAfter()).isEqualByComparingTo("700.00");

        TransactionView receiverView = transactionQueryService
                .findForCustomer(mehmet.getId(), null, PageRequest.of(0, 10))
                .getContent().get(0);
        assertThat(receiverView.direction()).isEqualTo("IN");
        assertThat(receiverView.signedAmount()).isEqualByComparingTo("300.00");
        assertThat(receiverView.counterparty()).isEqualTo("Ayşe Yılmaz");
        assertThat(receiverView.balanceAfter()).isEqualByComparingTo("500.00");

        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .containsExactly(AuditEventType.TRANSFER_SUCCESS);

        String csv = Files.readString(Path.of(dataDir, "transactions.csv"));
        assertThat(csv).contains("TRANSFER", "ayse", "mehmet", "300.00", "700.00", "500.00");
    }

    @Test
    void transferToSelfOrUnknownCustomerIsRejectedWithoutChangingBalances() {
        assertThatThrownBy(() -> bankingService.transfer(
                TransactionCommand.transfer(ayse.getId(), "ayse", new BigDecimal("10.00"), null, "127.0.0.1")))
                .isInstanceOf(com.patika.atm.exception.BusinessException.class)
                .hasMessageContaining("Kendi hesabınıza");

        assertThatThrownBy(() -> bankingService.transfer(
                TransactionCommand.transfer(ayse.getId(), "nobody", new BigDecimal("10.00"), null, "127.0.0.1")))
                .isInstanceOf(com.patika.atm.exception.ResourceNotFoundException.class);

        assertThat(customerRepository.findById(ayse.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("1000.00");
        assertThat(transactionRepository.count()).isZero();
        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .containsOnly(AuditEventType.TRANSFER_FAILED);
    }

    @Test
    void registrationHashesPasswordAndWritesDatabaseAndCsv() throws IOException {
        Customer created = authService.register(
                new RegisterCommand("Yeni Müşteri", "newuser", "newuser@test.local", "Secret123!"),
                "127.0.0.1");

        assertThat(created.getId()).isNotNull();
        assertThat(created.getPasswordHash()).isNotEqualTo("Secret123!").startsWith("$2");
        assertThat(passwordEncoder.matches("Secret123!", created.getPasswordHash())).isTrue();
        assertThat(customerRepository.findByUsernameIgnoreCase("newuser")).isPresent();
        assertThat(created.getAdmin().getId()).isEqualTo(admin.getId());

        String csv = Files.readString(Path.of(dataDir, "customers.csv"));
        assertThat(csv).contains("newuser", "Yeni Müşteri", "newuser@test.local", "0.00");
        assertThat(csv).doesNotContain("Secret123!", "$2a$");
        assertThat(fileStorageService.readCustomerRecords())
                .anyMatch(line -> line.contains("newuser"));

        assertThatThrownBy(() -> authService.register(
                new RegisterCommand("Kopya", "newuser", "copy@test.local", "Secret123!"), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("kullanıcı adı");
    }

    @Test
    void threeFailedLoginsBlockCustomerAndAdminCanUnlock() {
        LoginOutcome first = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(first.remainingAttempts()).isEqualTo(2);
        assertThat(first.blocked()).isFalse();

        LoginOutcome second = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(second.remainingAttempts()).isEqualTo(1);

        LoginOutcome third = authService.recordFailedLogin("ayse", "10.0.0.1");
        assertThat(third.blocked()).isTrue();
        assertThat(third.remainingAttempts()).isZero();

        Customer blocked = customerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(blocked.getStatus()).isEqualTo(AccountStatus.BLOCKED);
        assertThat(blocked.getFailedLoginAttempts()).isEqualTo(3);

        assertThat(authService.recordFailedLogin("ayse", "10.0.0.1").blocked()).isTrue();

        customerService.unlockCustomer(ayse.getId(), "admin", "10.0.0.1");
        Customer unlocked = customerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(unlocked.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(unlocked.getFailedLoginAttempts()).isZero();

        List<AuditEventType> types = auditEventRepository.findAll().stream().map(AuditEvent::getType).toList();
        assertThat(types).contains(AuditEventType.LOGIN_FAILED, AuditEventType.LOGIN_BLOCKED,
                AuditEventType.ACCOUNT_UNLOCKED);
    }

    @Test
    void successfulLoginResetsFailedAttemptsAndRecordsLastLogin() {
        authService.recordFailedLogin("ayse", "10.0.0.1");
        authService.recordSuccessfulLogin("ayse", "10.0.0.2");

        Customer customer = customerRepository.findById(ayse.getId()).orElseThrow();
        assertThat(customer.getFailedLoginAttempts()).isZero();
        assertThat(customer.getLastLoginAt()).isNotNull();
        assertThat(customer.getLastLoginIp()).isEqualTo("10.0.0.2");
        assertThat(auditEventRepository.findAll())
                .extracting(AuditEvent::getType)
                .contains(AuditEventType.LOGIN_FAILED, AuditEventType.LOGIN_SUCCESS);
    }
}
