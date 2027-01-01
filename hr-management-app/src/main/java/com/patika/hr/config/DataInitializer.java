package com.patika.hr.config;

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

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.AuditEvent;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.service.EmployeeFileRecord;
import com.patika.hr.service.FileStorageService;
import com.patika.hr.service.LeaveFileRecord;
import com.patika.hr.util.WorkingDayCounter;

/**
 * Creates demo accounts, leaves and login history on an empty database so the UI is
 * immediately explorable. Disable with {@code app.seed.enabled=false}.
 *
 * <p>Demo credentials (documented in README): admin / Admin123!, employees / Employee123!</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final String DEMO_ADMIN_PASSWORD = "Admin123!";
    private static final String DEMO_EMPLOYEE_PASSWORD = "Employee123!";

    private final AdminRepository adminRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final WorkingDayCounter workingDayCounter;

    public DataInitializer(AdminRepository adminRepository,
                           EmployeeRepository employeeRepository,
                           LeaveRequestRepository leaveRequestRepository,
                           AuditEventRepository auditEventRepository,
                           PasswordEncoder passwordEncoder,
                           FileStorageService fileStorageService,
                           WorkingDayCounter workingDayCounter) {
        this.adminRepository = adminRepository;
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
        this.workingDayCounter = workingDayCounter;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminRepository.count() > 0 || employeeRepository.count() > 0) {
            log.info("Database already contains data; demo seed skipped.");
            return;
        }

        Admin admin = adminRepository.save(Admin.builder()
                .username("admin")
                .fullName("PatikaHR Yöneticisi")
                .email("admin@patikahr.local")
                .title("İnsan Kaynakları Müdürü")
                .passwordHash(passwordEncoder.encode(DEMO_ADMIN_PASSWORD))
                .enabled(true)
                .build());

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();
        LocalDateTime tenDaysAgo = now.minusDays(10);

        Employee elif = createEmployee("elif", "Elif Şahin", "elif.sahin@patikahr.local",
                Department.ENGINEERING, "Kıdemli Yazılım Geliştirici", EmploymentType.FULL_TIME,
                "85000.00", today.minusYears(3).minusMonths(2), tenDaysAgo, admin);
        Employee mert = createEmployee("mert", "Mert Aydın", "mert.aydin@patikahr.local",
                Department.SALES, "Satış Uzmanı", EmploymentType.FULL_TIME,
                "52000.00", today.minusYears(1).minusMonths(4), tenDaysAgo.plusHours(1), admin);
        Employee zeynep = createEmployee("zeynep", "Zeynep Kaya", "zeynep.kaya@patikahr.local",
                Department.MARKETING, "Pazarlama Yöneticisi", EmploymentType.FULL_TIME,
                "68000.00", today.minusYears(4).minusMonths(6), tenDaysAgo.plusHours(2), admin);
        Employee can = createEmployee("can", "Can Öztürk", "can.ozturk@patikahr.local",
                Department.SUPPORT, "Destek Uzmanı", EmploymentType.PART_TIME,
                "28000.00", today.minusMonths(11), tenDaysAgo.plusHours(3), admin);
        Employee deniz = createEmployee("deniz", "Deniz Arslan", "deniz.arslan@patikahr.local",
                Department.ENGINEERING, "Yazılım Geliştirici", EmploymentType.CONTRACT,
                "32000.00", today.minusMonths(2), tenDaysAgo.plusHours(4), admin);

        seedRegistrationAudit(elif, tenDaysAgo);
        seedRegistrationAudit(mert, tenDaysAgo.plusHours(1));
        seedRegistrationAudit(zeynep, tenDaysAgo.plusHours(2));
        seedRegistrationAudit(can, tenDaysAgo.plusHours(3));
        seedRegistrationAudit(deniz, tenDaysAgo.plusHours(4));

        // Leave history: one employee is on approved leave today, others cover pending, rejected
        // and upcoming leave cases.
        seedLeave(elif, LeaveType.ANNUAL, today.minusDays(1), today.plusDays(3),
                "Yıllık izin", LeaveStatus.APPROVED, "LV-SEED-0001",
                now.minusDays(4), now.minusDays(2), admin);
        seedLeave(mert, LeaveType.SICK, today.minusDays(12), today.minusDays(8),
                "Grip raporu", LeaveStatus.APPROVED, "LV-SEED-0002",
                now.minusDays(13), now.minusDays(12), admin);
        seedLeave(zeynep, LeaveType.ANNUAL, today.plusDays(7), today.plusDays(11),
                "Aile ziyareti", LeaveStatus.PENDING, "LV-SEED-0003",
                now.minusHours(6), null, admin);
        seedLeave(can, LeaveType.UNPAID, today.plusDays(3), today.plusDays(7),
                "Kişisel işler", LeaveStatus.REJECTED, "LV-SEED-0004",
                now.minusDays(2), now.minusDays(1), admin);
        seedLeave(deniz, LeaveType.ANNUAL, today.plusDays(20), today.plusDays(24),
                "Tatil", LeaveStatus.APPROVED, "LV-SEED-0005",
                now.minusDays(1), now.minusHours(2), admin);

        // Login history: two employees signed in today, one yesterday.
        LocalDateTime elifLogin = now.minusMinutes(85);
        LocalDateTime zeynepLogin = now.minusMinutes(35);
        LocalDateTime mertLogin = today.minusDays(1).atTime(20, 15);
        seedLogin(elif, elifLogin, "192.168.1.24");
        seedLogin(zeynep, zeynepLogin, "192.168.1.31");
        seedLogin(mert, mertLogin, "192.168.1.42");

        log.info("Demo data seeded: 1 admin, 5 employees, 5 leave requests, login history.");
        log.info("Demo accounts created: admin (ADMIN); elif, mert, zeynep, can, deniz (EMPLOYEE). "
                + "See README for the demo credentials.");
    }

    private Employee createEmployee(String username,
                                    String fullName,
                                    String email,
                                    Department department,
                                    String position,
                                    EmploymentType employmentType,
                                    String salary,
                                    LocalDate hireDate,
                                    LocalDateTime createdAt,
                                    Admin admin) {
        Employee employee = employeeRepository.save(Employee.builder()
                .username(username)
                .fullName(fullName)
                .email(email)
                .passwordHash(passwordEncoder.encode(DEMO_EMPLOYEE_PASSWORD))
                .department(department)
                .position(position)
                .employmentType(employmentType)
                .salary(new BigDecimal(salary))
                .hireDate(hireDate)
                .accountStatus(AccountStatus.ACTIVE)
                .failedLoginAttempts(0)
                .admin(admin)
                .createdAt(createdAt)
                .build());

        fileStorageService.appendEmployeeRecord(new EmployeeFileRecord(
                employee.getCreatedAt(),
                employee.getId(),
                employee.getUsername(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getPosition(),
                employee.getEmploymentType(),
                employee.getSalary(),
                employee.getHireDate(),
                employee.getAccountStatus()));
        return employee;
    }

    private void seedRegistrationAudit(Employee employee, LocalDateTime createdAt) {
        saveAudit(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message("Yeni çalışan kaydı: " + employee.getUsername())
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());
    }

    private void seedLeave(Employee employee,
                           LeaveType type,
                           LocalDate startDate,
                           LocalDate endDate,
                           String reason,
                           LeaveStatus status,
                           String referenceNo,
                           LocalDateTime createdAt,
                           LocalDateTime reviewedAt,
                           Admin reviewer) {
        int days = workingDayCounter.count(startDate, endDate);
        LeaveRequest leave = leaveRequestRepository.save(LeaveRequest.builder()
                .referenceNo(referenceNo)
                .employee(employee)
                .type(type)
                .startDate(startDate)
                .endDate(endDate)
                .days(days)
                .status(status)
                .reason(reason)
                .reviewedBy(status == LeaveStatus.PENDING ? null : reviewer)
                .reviewedAt(status == LeaveStatus.PENDING ? null : reviewedAt)
                .createdAt(createdAt)
                .build());

        LocalDateTime occurredAt = reviewedAt != null ? reviewedAt : createdAt;
        fileStorageService.appendLeaveRecord(new LeaveFileRecord(
                occurredAt,
                leave.getReferenceNo(),
                employee.getUsername(),
                type,
                startDate,
                endDate,
                days,
                status,
                reason));

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.LEAVE_REQUESTED)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .referenceNo(referenceNo)
                .message("İzin talebi: " + type.getLabel() + " (" + startDate + " → " + endDate
                        + ", " + days + " iş günü).")
                .ipAddress("127.0.0.1")
                .createdAt(createdAt)
                .build());

        if (status == LeaveStatus.APPROVED) {
            saveAudit(AuditEvent.builder()
                    .type(AuditEventType.LEAVE_APPROVED)
                    .actorUsername(reviewer.getUsername())
                    .employee(employee)
                    .referenceNo(referenceNo)
                    .message("İzin onaylandı: " + employee.getFullName() + " (" + startDate + " → " + endDate + ").")
                    .ipAddress("127.0.0.1")
                    .createdAt(reviewedAt)
                    .build());
        } else if (status == LeaveStatus.REJECTED) {
            saveAudit(AuditEvent.builder()
                    .type(AuditEventType.LEAVE_REJECTED)
                    .actorUsername(reviewer.getUsername())
                    .employee(employee)
                    .referenceNo(referenceNo)
                    .message("İzin reddedildi: " + employee.getFullName() + " (" + startDate + " → " + endDate + ").")
                    .ipAddress("127.0.0.1")
                    .createdAt(reviewedAt)
                    .build());
        }
    }

    private void seedLogin(Employee employee, LocalDateTime loginAt, String ipAddress) {
        employee.setLastLoginAt(loginAt);
        employee.setLastLoginIp(ipAddress);
        employeeRepository.save(employee);

        saveAudit(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(employee.getUsername())
                .employee(employee)
                .message("Çalışan sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .createdAt(loginAt)
                .build());
    }

    private void saveAudit(AuditEvent event) {
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} employeeId={} amount={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getEmployee() != null ? saved.getEmployee().getId() : "-",
                saved.getAmount() != null ? saved.getAmount().toPlainString() : "-",
                saved.getReferenceNo() != null ? saved.getReferenceNo() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
    }
}
