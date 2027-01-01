package com.patika.hr;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.dto.AdminDashboard;
import com.patika.hr.dto.AuditView;
import com.patika.hr.dto.DepartmentPayroll;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.LoginEventView;
import com.patika.hr.dto.PayrollSummary;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.service.AuditService;
import com.patika.hr.service.DashboardService;
import com.patika.hr.service.EmployeeService;
import com.patika.hr.service.LeaveService;
import com.patika.hr.service.PayrollService;
import com.patika.hr.service.command.LeaveRequestCommand;
import com.patika.hr.service.export.EmployeeCsvExporter;
import com.patika.hr.service.export.LeaveCsvExporter;

@SpringBootTest
@ActiveProfiles("test")
class ReportingIntegrationTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private PayrollService payrollService;
    @Autowired
    private EmployeeService employeeService;
    @Autowired
    private LeaveService leaveService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private EmployeeCsvExporter employeeCsvExporter;
    @Autowired
    private LeaveCsvExporter leaveCsvExporter;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private LeaveRequestRepository leaveRequestRepository;
    @Autowired
    private AuditEventRepository auditEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.data-dir}")
    private String dataDir;

    private Admin admin;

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
                .passwordHash(passwordEncoder.encode("Admin123!"))
                .enabled(true)
                .build());

        Employee elif = createEmployee("elif", "Elif Şahin", Department.ENGINEERING,
                "Kıdemli Yazılım Geliştirici", "85000.00", LocalDate.now().minusYears(3), admin);
        createEmployee("deniz", "Deniz Arslan", Department.ENGINEERING,
                "Yazılım Geliştirici", "32000.00", LocalDate.now().minusMonths(2), admin);
        createEmployee("mert", "Mert Aydın", Department.SALES,
                "Satış Uzmanı", "52000.00", LocalDate.now().minusYears(1), admin);
        createEmployee("zeynep", "Zeynep Kaya", Department.MARKETING,
                "Pazarlama Yöneticisi", "68000.00", LocalDate.now().minusYears(4), admin);
        createEmployee("can", "Can Öztürk", Department.SUPPORT,
                "Destek Uzmanı", "28000.00", LocalDate.now().minusMonths(11), admin);

        LocalDate today = LocalDate.now();
        LeaveRequest approvedToday = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, today, today.plusDays(4), "Yıllık izin"), "127.0.0.1");
        leaveService.approveLeave(approvedToday.getId(), "admin", "127.0.0.1");

        LocalDate monday = nextMonday();
        Employee zeynep = employeeRepository.findByUsernameIgnoreCase("zeynep").orElseThrow();
        leaveService.requestLeave(zeynep.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, monday, monday.plusDays(2), "Aile ziyareti"), "127.0.0.1");

        Employee mert = employeeRepository.findByUsernameIgnoreCase("mert").orElseThrow();
        LeaveRequest rejected = leaveService.requestLeave(mert.getId(),
                new LeaveRequestCommand(LeaveType.SICK, monday.plusDays(7), monday.plusDays(8), "Rapor"), "127.0.0.1");
        leaveService.rejectLeave(rejected.getId(), "admin", "127.0.0.1");

        auditService.recordLoginSuccess(elif, "10.0.0.1");
        auditService.recordLoginSuccess(zeynep, "10.0.0.2");
        auditService.recordAdminLogin(admin, "10.0.0.9");
    }

    @Test
    void payrollSummaryAggregatesWithStreams() {
        PayrollSummary summary = payrollService.summary(admin.getId());

        assertThat(summary.employeeCount()).isEqualTo(5);
        assertThat(summary.totalMonthlyPayroll()).isEqualByComparingTo("265000.00");
        assertThat(summary.averageSalary()).isEqualByComparingTo("53000.00");
        assertThat(summary.minSalary()).isEqualByComparingTo("28000.00");
        assertThat(summary.maxSalary()).isEqualByComparingTo("85000.00");
        assertThat(summary.annualPayrollEstimate()).isEqualByComparingTo("3180000.00");
        assertThat(summary.topEarners()).hasSize(5);
        assertThat(summary.topEarners().get(0).username()).isEqualTo("elif");

        assertThat(summary.departments()).hasSize(4);
        DepartmentPayroll engineering = summary.departments().stream()
                .filter(dept -> dept.department() == Department.ENGINEERING)
                .findFirst().orElseThrow();
        assertThat(engineering.employeeCount()).isEqualTo(2);
        assertThat(engineering.totalSalary()).isEqualByComparingTo("117000.00");
        assertThat(engineering.averageSalary()).isEqualByComparingTo("58500.00");
        assertThat(engineering.sharePercent()).isEqualTo(44);

        assertThat(employeeService.findPayrollEmployees(admin.getId()))
                .extracting(employee -> employee.salary())
                .containsExactly(new BigDecimal("85000.00"), new BigDecimal("68000.00"),
                        new BigDecimal("52000.00"), new BigDecimal("32000.00"), new BigDecimal("28000.00"));
    }

    @Test
    void adminDashboardCombinesEmployeeLeaveAndPayrollData() {
        AdminDashboard dashboard = dashboardService.adminDashboard(admin.getId());

        assertThat(dashboard.employeeCount()).isEqualTo(5);
        assertThat(dashboard.activeCount()).isEqualTo(5);
        assertThat(dashboard.blockedCount()).isZero();
        assertThat(dashboard.totalMonthlyPayroll()).isEqualByComparingTo("265000.00");
        assertThat(dashboard.averageSalary()).isEqualByComparingTo("53000.00");
        assertThat(dashboard.pendingLeaveCount()).isEqualTo(1);
        assertThat(dashboard.onLeaveTodayCount()).isEqualTo(1);
        assertThat(dashboard.todayLoginCount()).isEqualTo(2);
        assertThat(dashboard.departmentPayroll()).hasSize(4);
        assertThat(dashboard.recentLeaves()).hasSize(3);
        assertThat(dashboard.todayLeaves()).hasSize(1);
        assertThat(dashboard.todayLeaves().get(0).employeeName()).isEqualTo("Elif Şahin");
    }

    @Test
    void employeeDetailAndTodayLoginsAreCalculated() {
        Employee elif = employeeRepository.findByUsernameIgnoreCase("elif").orElseThrow();
        EmployeeDetail detail = employeeService.getEmployeeDetail(elif.getId());

        assertThat(detail.fullName()).isEqualTo("Elif Şahin");
        assertThat(detail.department()).isEqualTo(Department.ENGINEERING);
        assertThat(detail.salary()).isEqualByComparingTo("85000.00");
        assertThat(detail.maskedPassword()).isEqualTo("••••••••");
        assertThat(detail.pendingLeaveCount()).isZero();
        assertThat(detail.approvedLeaveDaysThisYear()).isPositive();
        assertThat(detail.totalLeaveCount()).isEqualTo(1);
        assertThat(detail.yearsOfService()).isGreaterThanOrEqualTo(2);

        Page<LoginEventView> logins = auditService.findTodayEmployeeLogins(PageRequest.of(0, 10));
        assertThat(logins.getTotalElements()).isEqualTo(2);
        assertThat(logins.getContent()).extracting(LoginEventView::username)
                .containsExactlyInAnyOrder("elif", "zeynep");
        assertThat(auditService.countTodayEmployeeLogins()).isEqualTo(2);
        assertThat(auditService.findLoginHistory(elif.getId(), 5)).hasSize(1);
    }

    @Test
    void auditTrailIsPagedAndFilterable() {
        Page<AuditView> all = auditService.findAudits(null, PageRequest.of(0, 5));
        assertThat(all.getTotalElements()).isEqualTo(8);
        assertThat(all.getContent()).hasSize(5);

        Page<AuditView> approved = auditService.findAudits(
                AuditEventType.LEAVE_APPROVED, PageRequest.of(0, 10));
        assertThat(approved.getTotalElements()).isEqualTo(1);
        assertThat(approved.getContent().get(0).actorUsername()).isEqualTo("admin");
        assertThat(approved.getContent().get(0).referenceNo()).startsWith("LV-");

        AuditEventType exportType = AuditEventType.EXPORT;
        auditService.recordExport("admin", "employees.csv", 5, "127.0.0.1");
        assertThat(auditService.findAudits(exportType, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
    }

    @Test
    void csvExportersUseHeadersAndNeverIncludePasswords() throws IOException {
        List<com.patika.hr.service.EmployeeFileRecord> employeeRecords = employeeService.exportRecords(admin.getId());
        assertThat(employeeRecords).hasSize(5);

        StringWriter employeeWriter = new StringWriter();
        employeeCsvExporter.export(employeeWriter, employeeRecords);
        String employeeCsv = employeeWriter.toString();
        assertThat(employeeCsv)
                .startsWith(EmployeeCsvExporter.HEADER)
                .contains("Elif Şahin", "ENGINEERING", "85000.00", "ACTIVE")
                .doesNotContain("Employee123!", "$2a$");

        List<com.patika.hr.service.LeaveFileRecord> leaveRecords = leaveService.exportRecords(admin.getId());
        assertThat(leaveRecords).hasSize(3);

        StringWriter leaveWriter = new StringWriter();
        leaveCsvExporter.export(leaveWriter, leaveRecords);
        String leaveCsv = leaveWriter.toString();
        assertThat(leaveCsv)
                .startsWith(LeaveCsvExporter.HEADER)
                .contains("ANNUAL", "APPROVED", "PENDING", "REJECTED", "elif", "zeynep");

        Page<com.patika.hr.dto.LeaveView> approvedLeaves = leaveService.findLeavesForAdmin(
                admin.getId(), LeaveStatus.APPROVED, LeaveType.ANNUAL, PageRequest.of(0, 10));
        assertThat(approvedLeaves.getTotalElements()).isEqualTo(1);
    }

    private Employee createEmployee(String username, String fullName, Department department,
                                    String position, String salary, LocalDate hireDate, Admin admin) {
        return employeeRepository.save(Employee.builder()
                .username(username)
                .fullName(fullName)
                .email(username + "@test.local")
                .passwordHash(passwordEncoder.encode("Employee123!"))
                .department(department)
                .position(position)
                .employmentType(EmploymentType.FULL_TIME)
                .salary(new BigDecimal(salary))
                .hireDate(hireDate)
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .build());
    }

    private LocalDate nextMonday() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() != DayOfWeek.MONDAY) {
            date = date.plusDays(1);
        }
        return date;
    }
}
