package com.patika.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.AuditEvent;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.EmployeeSummary;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.DuplicateResourceException;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.service.AuthService;
import com.patika.hr.service.EmployeeService;
import com.patika.hr.service.FileStorageService;
import com.patika.hr.service.command.EmployeeUpdateCommand;
import com.patika.hr.service.command.RegisterCommand;
import com.patika.hr.service.result.LoginOutcome;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndEmployeeIntegrationTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private EmployeeService employeeService;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private LeaveRequestRepository leaveRequestRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private FileStorageService fileStorageService;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;
    private Employee elif;

    @BeforeEach
    void setUp() throws IOException {
        auditEventRepository.deleteAll();
        leaveRequestRepository.deleteAll();
        employeeRepository.deleteAll();
        adminRepository.deleteAll();
        Files.deleteIfExists(Path.of(dataDir, "employees.csv"));
        Files.deleteIfExists(Path.of(dataDir, "leaves.csv"));

        admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("Test İK")
                .email("admin@test.local")
                .title("İK Müdürü")
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        elif = employeeRepository.save(Employee.builder()
                .username("elif")
                .fullName("Elif Şahin")
                .email("elif@test.local")
                .passwordHash(passwordEncoder.encode("Employee123!"))
                .department(Department.ENGINEERING)
                .position("Kıdemli Yazılım Geliştirici")
                .employmentType(EmploymentType.FULL_TIME)
                .salary(new BigDecimal("85000.00"))
                .hireDate(LocalDate.now().minusYears(3))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    @Test
    void registrationHashesPasswordAndWritesDatabaseAndCsv() throws IOException {
        Employee created = authService.register(new RegisterCommand(
                "Yeni Çalışan", "newuser", "newuser@test.local",
                Department.SUPPORT, "Destek Uzmanı", "Secret123!"), "127.0.0.1");

        assertThat(created.getId()).isNotNull();
        assertThat(created.getPasswordHash()).isNotEqualTo("Secret123!").startsWith("$2");
        assertThat(passwordEncoder.matches("Secret123!", created.getPasswordHash())).isTrue();
        assertThat(created.getAdmin().getId()).isEqualTo(admin.getId());
        assertThat(created.getEmploymentType()).isEqualTo(EmploymentType.FULL_TIME);
        assertThat(created.getSalary()).isEqualByComparingTo("0.00");
        assertThat(created.getHireDate()).isEqualTo(LocalDate.now());

        String csv = Files.readString(Path.of(dataDir, "employees.csv"));
        assertThat(csv).contains("newuser", "Yeni Çalışan", "SUPPORT", "Destek Uzmanı", "0.00", "ACTIVE");
        assertThat(csv).doesNotContain("Secret123!", "$2a$");
        assertThat(fileStorageService.readEmployeeRecords())
                .anyMatch(line -> line.contains("newuser"));

        assertThatThrownBy(() -> authService.register(new RegisterCommand(
                "Kopya", "newuser", "copy@test.local", Department.SALES, "Satış", "Secret123!"), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("kullanıcı adı");

        assertThatThrownBy(() -> authService.register(new RegisterCommand(
                "Kopya", "otheruser", "elif@test.local", Department.SALES, "Satış", "Secret123!"), "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("e-posta");
    }

    @Test
    void threeFailedLoginsBlockEmployeeAndAdminUnlocks() {
        LoginOutcome first = authService.recordFailedLogin("elif", "10.0.0.1");
        assertThat(first.remainingAttempts()).isEqualTo(2);

        LoginOutcome second = authService.recordFailedLogin("elif", "10.0.0.1");
        assertThat(second.remainingAttempts()).isEqualTo(1);

        LoginOutcome third = authService.recordFailedLogin("elif", "10.0.0.1");
        assertThat(third.blocked()).isTrue();
        assertThat(third.remainingAttempts()).isZero();

        Employee blocked = employeeRepository.findById(elif.getId()).orElseThrow();
        assertThat(blocked.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
        assertThat(blocked.getFailedLoginAttempts()).isEqualTo(3);
        assertThat(authService.recordFailedLogin("elif", "10.0.0.1").blocked()).isTrue();

        employeeService.unlockEmployee(elif.getId(), "admin", "10.0.0.1");
        Employee unlocked = employeeRepository.findById(elif.getId()).orElseThrow();
        assertThat(unlocked.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(unlocked.getFailedLoginAttempts()).isZero();

        List<AuditEventType> types = auditEventRepository.findAll().stream().map(AuditEvent::getType).toList();
        assertThat(types).contains(AuditEventType.LOGIN_FAILED, AuditEventType.LOGIN_BLOCKED,
                AuditEventType.EMPLOYEE_UNLOCKED);
    }

    @Test
    void successfulLoginResetsFailedAttemptsAndStoresLastLogin() {
        authService.recordFailedLogin("elif", "10.0.0.1");
        authService.recordSuccessfulLogin("elif", "10.0.0.2");

        Employee employee = employeeRepository.findById(elif.getId()).orElseThrow();
        assertThat(employee.getFailedLoginAttempts()).isZero();
        assertThat(employee.getLastLoginAt()).isNotNull();
        assertThat(employee.getLastLoginIp()).isEqualTo("10.0.0.2");
    }

    @Test
    void employeeUpdateChangesSalaryAndWritesAuditEvents() {
        employeeService.updateEmployee(new EmployeeUpdateCommand(
                elif.getId(), "Elif Şahin", "elif@test.local", Department.SALES,
                "Satış Müdürü", EmploymentType.FULL_TIME, new BigDecimal("90000.00"), elif.getHireDate()),
                "admin", "127.0.0.1");

        Employee updated = employeeRepository.findById(elif.getId()).orElseThrow();
        assertThat(updated.getSalary()).isEqualByComparingTo("90000.00");
        assertThat(updated.getDepartment()).isEqualTo(Department.SALES);
        assertThat(updated.getPosition()).isEqualTo("Satış Müdürü");

        List<AuditEvent> audits = auditEventRepository.findAll();
        assertThat(audits).extracting(AuditEvent::getType)
                .contains(AuditEventType.SALARY_UPDATED, AuditEventType.EMPLOYEE_UPDATED);
        AuditEvent salaryAudit = audits.stream()
                .filter(event -> event.getType() == AuditEventType.SALARY_UPDATED)
                .findFirst().orElseThrow();
        assertThat(salaryAudit.getAmount()).isEqualByComparingTo("90000.00");
        assertThat(salaryAudit.getMessage()).contains("85.000,00", "90.000,00");

        EmployeeDetail detail = employeeService.getEmployeeDetail(elif.getId());
        assertThat(detail.salary()).isEqualByComparingTo("90000.00");
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(employeeService.exportRecords(admin.getId()).get(0).salary()).isEqualByComparingTo("90000.00");
    }

    @Test
    void employeeUpdateRejectsDuplicateEmailAndFutureHireDate() {
        Employee other = employeeRepository.save(Employee.builder()
                .username("mert")
                .fullName("Mert Aydın")
                .email("mert@test.local")
                .passwordHash(passwordEncoder.encode("Employee123!"))
                .department(Department.SALES)
                .position("Satış Uzmanı")
                .employmentType(EmploymentType.FULL_TIME)
                .salary(new BigDecimal("52000.00"))
                .hireDate(LocalDate.now().minusYears(1))
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());

        assertThatThrownBy(() -> employeeService.updateEmployee(new EmployeeUpdateCommand(
                elif.getId(), "Elif Şahin", other.getEmail(), elif.getDepartment(), elif.getPosition(),
                elif.getEmploymentType(), elif.getSalary(), elif.getHireDate()), "admin", "127.0.0.1"))
                .isInstanceOf(DuplicateResourceException.class);

        assertThatThrownBy(() -> employeeService.updateEmployee(new EmployeeUpdateCommand(
                elif.getId(), "Elif Şahin", elif.getEmail(), elif.getDepartment(), elif.getPosition(),
                elif.getEmploymentType(), elif.getSalary(), LocalDate.now().plusDays(1)), "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("gelecekte");
    }

    @Test
    void employeeListIsPagedAndFilteredWithSpecifications() {
        for (int i = 1; i <= 11; i++) {
            String number = String.format("%02d", i);
            employeeRepository.save(Employee.builder()
                    .username("user" + number)
                    .fullName("Çalışan " + number)
                    .email("user" + number + "@test.local")
                    .passwordHash(passwordEncoder.encode("Employee123!"))
                    .department(i % 2 == 0 ? Department.SUPPORT : Department.SALES)
                    .position("Uzman")
                    .employmentType(EmploymentType.FULL_TIME)
                    .salary(new BigDecimal(i * 1000).setScale(2))
                    .hireDate(LocalDate.now().minusMonths(i))
                    .accountStatus(i == 5 ? AccountStatus.BLOCKED : AccountStatus.ACTIVE)
                    .failedLoginAttempts(i == 5 ? 3 : 0)
                    .admin(admin)
                    .build());
        }

        Page<EmployeeSummary> firstPage = employeeService.findEmployeeViews(
                admin.getId(), null, null, null, PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "id")));
        assertThat(firstPage.getTotalElements()).isEqualTo(12);
        assertThat(firstPage.getContent()).hasSize(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);

        Page<EmployeeSummary> search = employeeService.findEmployeeViews(
                admin.getId(), "user07", null, null, PageRequest.of(0, 10));
        assertThat(search.getTotalElements()).isEqualTo(1);
        assertThat(search.getContent().get(0).email()).isEqualTo("user07@test.local");

        Page<EmployeeSummary> engineering = employeeService.findEmployeeViews(
                admin.getId(), null, Department.ENGINEERING, null, PageRequest.of(0, 10));
        assertThat(engineering.getTotalElements()).isEqualTo(1);

        Page<EmployeeSummary> blocked = employeeService.findEmployeeViews(
                admin.getId(), null, null, AccountStatus.BLOCKED, PageRequest.of(0, 10));
        assertThat(blocked.getTotalElements()).isEqualTo(1);
        assertThat(blocked.getContent().get(0).username()).isEqualTo("user05");

        Page<EmployeeSummary> supportQuery = employeeService.findEmployeeViews(
                admin.getId(), "Çalışan", Department.SUPPORT, AccountStatus.ACTIVE, PageRequest.of(0, 20));
        assertThat(supportQuery.getTotalElements()).isEqualTo(5);
    }
}
