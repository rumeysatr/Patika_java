package com.patika.atm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.atm.domain.Admin;
import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.dto.AdminDashboard;
import com.patika.atm.dto.AuditView;
import com.patika.atm.dto.CustomerSummary;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.AuditEventRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.AuditService;
import com.patika.atm.service.BankingService;
import com.patika.atm.service.CsvFileStorageService;
import com.patika.atm.service.CustomerService;
import com.patika.atm.service.DashboardService;
import com.patika.atm.service.TransactionQueryService;
import com.patika.atm.service.command.TransactionCommand;

@SpringBootTest
@ActiveProfiles("test")
class AdminReportingIntegrationTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private CustomerService customerService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private BankingService bankingService;
    @Autowired
    private TransactionQueryService transactionQueryService;
    @Autowired
    private CsvFileStorageService csvFileStorageService;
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

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private Customer firstCustomer;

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

        for (int i = 1; i <= 12; i++) {
            String number = String.format("%02d", i);
            Customer customer = customerRepository.save(Customer.builder()
                    .username("user" + number)
                    .fullName("Müşteri " + number)
                    .email("user" + number + "@test.local")
                    .passwordHash(passwordEncoder.encode("Customer123!"))
                    .balance(new BigDecimal(i * 100).setScale(2))
                    .status(i == 5 ? AccountStatus.BLOCKED : AccountStatus.ACTIVE)
                    .failedLoginAttempts(i == 5 ? 3 : 0)
                    .admin(admin)
                    .build());
            if (i == 1) {
                firstCustomer = customer;
            }
        }

        // One completed transaction today.
        bankingService.deposit(TransactionCommand.deposit(
                firstCustomer.getId(), new BigDecimal("500.00"), "Test yatırma", "127.0.0.1"));

        // Two customer logins today, one older (yesterday) login and one admin login.
        auditService.recordLoginSuccess(firstCustomer, "10.0.0.1");
        auditService.recordLoginSuccess(customerRepository.findByUsernameIgnoreCase("user02").orElseThrow(), "10.0.0.2");
        auditEventRepository.save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername("user03")
                .customer(customerRepository.findByUsernameIgnoreCase("user03").orElseThrow())
                .message("Dünkü giriş")
                .ipAddress("10.0.0.3")
                .createdAt(LocalDateTime.now().minusDays(1))
                .build());
        auditService.recordAdminLogin(admin, "10.0.0.9");
    }

    @Test
    void customerListIsPagedSearchableAndUsesInnerJoin() {
        Page<CustomerSummary> firstPage = customerService.findCustomerViews(
                admin.getId(), null, PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "id")));

        assertThat(firstPage.getTotalElements()).isEqualTo(12);
        assertThat(firstPage.getContent()).hasSize(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);
        assertThat(firstPage.getContent().get(0).username()).isEqualTo("user01");

        PageRequest secondPageRequest = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "id"));
        Page<CustomerSummary> secondPage = customerService.findCustomerViews(admin.getId(), null, secondPageRequest);
        assertThat(secondPage.getContent()).hasSize(5);
        assertThat(secondPage.getContent().get(0).username()).isEqualTo("user06");

        Page<CustomerSummary> search = customerService.findCustomerViews(
                admin.getId(), "user07", PageRequest.of(0, 10));
        assertThat(search.getTotalElements()).isEqualTo(1);
        assertThat(search.getContent().get(0).email()).isEqualTo("user07@test.local");

        assertThat(customerService.findCustomerViews(
                admin.getId(), "no-such-customer", PageRequest.of(0, 10)).getTotalElements()).isZero();
    }

    @Test
    void todaysLoginsOnlyIncludeCustomerLoginsFromToday() {
        assertThat(auditService.countTodayCustomerLogins()).isEqualTo(2);

        Page<LoginEventView> logins = auditService.findTodayCustomerLogins(PageRequest.of(0, 10));
        assertThat(logins.getTotalElements()).isEqualTo(2);
        assertThat(logins.getContent())
                .extracting(LoginEventView::username)
                .containsExactlyInAnyOrder("user01", "user02");
        assertThat(logins.getContent())
                .allSatisfy(login -> assertThat(login.occurredAt().toLocalDate())
                        .isEqualTo(java.time.LocalDate.now()));
    }

    @Test
    void auditTrailIsPagedAndFilterable() {
        Page<AuditView> all = auditService.findAudits(null, PageRequest.of(0, 5));
        assertThat(all.getTotalElements()).isEqualTo(5);
        assertThat(all.getContent()).hasSize(5);

        Page<AuditView> deposits = auditService.findAudits(AuditEventType.DEPOSIT_SUCCESS, PageRequest.of(0, 10));
        assertThat(deposits.getTotalElements()).isEqualTo(1);
        assertThat(deposits.getContent().get(0).actorUsername()).isEqualTo("user01");
        assertThat(deposits.getContent().get(0).referenceNo()).startsWith("TRX-");
    }

    @Test
    void adminDashboardAggregatesWithStreams() {
        AdminDashboard dashboard = dashboardService.adminDashboard(admin.getId());

        assertThat(dashboard.customerCount()).isEqualTo(12);
        // 100 + ... + 1200 = 7800, plus the 500 deposit.
        assertThat(dashboard.totalBalance()).isEqualByComparingTo("8300.00");
        assertThat(dashboard.todayLoginCount()).isEqualTo(2);
        assertThat(dashboard.todayVolume()).isEqualByComparingTo("500.00");
        assertThat(dashboard.todayTransactionCount()).isEqualTo(1);
        assertThat(dashboard.weeklySeries()).hasSize(7);
        assertThat(dashboard.weeklySeries().get(6).amount()).isEqualByComparingTo("500.00");
        assertThat(dashboard.weeklySeries().get(6).barPercent()).isGreaterThan(0);
        assertThat(dashboard.topCustomers()).hasSize(5);
        assertThat(dashboard.topCustomers().get(0).username()).isEqualTo("user12");
        assertThat(dashboard.recentTransactions()).hasSize(1);
        assertThat(dashboard.todayLogins()).hasSize(2);
    }

    @Test
    void exportRecordsProduceCsvWithHeadersAndNoPasswords() throws IOException {
        List<com.patika.atm.service.CustomerFileRecord> customerRecords = customerService.exportRecords(admin.getId());
        assertThat(customerRecords).hasSize(12);

        StringWriter customerWriter = new StringWriter();
        csvFileStorageService.writeCustomersCsv(customerWriter, customerRecords);
        String customerCsv = customerWriter.toString();
        assertThat(customerCsv)
                .startsWith(CsvFileStorageService.CUSTOMER_HEADER)
                .contains("Müşteri 01", "user01", "600.00")
                .doesNotContain("Customer123!", "$2a$");

        List<com.patika.atm.service.TransactionFileRecord> transactionRecords = transactionQueryService.exportRecords();
        assertThat(transactionRecords).hasSize(1);

        StringWriter transactionWriter = new StringWriter();
        csvFileStorageService.writeTransactionsCsv(transactionWriter, transactionRecords);
        assertThat(transactionWriter.toString())
                .startsWith(CsvFileStorageService.TRANSACTION_HEADER)
                .contains("DEPOSIT", "user01", "500.00");
    }
}
