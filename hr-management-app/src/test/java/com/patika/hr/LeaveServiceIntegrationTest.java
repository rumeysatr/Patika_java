package com.patika.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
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
import com.patika.hr.dto.LeaveView;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.ErrorCode;
import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.AuditEventRepository;
import com.patika.hr.repository.EmployeeRepository;
import com.patika.hr.repository.LeaveRequestRepository;
import com.patika.hr.service.AuditService;
import com.patika.hr.service.FileStorageService;
import com.patika.hr.service.LeaveService;
import com.patika.hr.service.command.LeaveRequestCommand;
import com.patika.hr.util.WorkingDayCounter;

@SpringBootTest
@ActiveProfiles("test")
class LeaveServiceIntegrationTest {

    @Autowired
    private LeaveService leaveService;
    @Autowired
    private AuditService auditService;
    @Autowired
    private WorkingDayCounter workingDayCounter;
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
    void workingDayCounterCountsOnlyWeekdays() {
        LocalDate monday = nextMonday();
        assertThat(workingDayCounter.count(monday, monday.plusDays(4))).isEqualTo(5);
        assertThat(workingDayCounter.count(monday.plusDays(4), monday.plusDays(7))).isEqualTo(2);
        assertThat(workingDayCounter.count(monday.plusDays(5), monday.plusDays(6))).isZero();
        assertThat(workingDayCounter.count(monday.plusDays(4), monday)).isZero();
    }

    @Test
    void requestLeaveCreatesPendingRequestAndWritesAuditAndCsv() throws IOException {
        LocalDate start = nextMonday();
        LocalDate end = start.plusDays(4);

        LeaveRequest leave = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start, end, "Yıllık izin"), "127.0.0.1");

        assertThat(leave.getReferenceNo()).startsWith("LV-");
        assertThat(leave.getStatus()).isEqualTo(LeaveStatus.PENDING);
        assertThat(leave.getDays()).isEqualTo(5);
        assertThat(leave.getEmployee().getId()).isEqualTo(elif.getId());

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .containsExactly(AuditEventType.LEAVE_REQUESTED);

        String csv = Files.readString(Path.of(dataDir, "leaves.csv"));
        assertThat(csv).contains(leave.getReferenceNo(), "elif", "ANNUAL", "5", "PENDING", "Yıllık izin");
        assertThat(fileStorageService.readLeaveRecords())
                .anyMatch(line -> line.contains(leave.getReferenceNo()));
    }

    @Test
    void overlappingLeaveRequestIsRejected() {
        LocalDate start = nextMonday();
        leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start, start.plusDays(4), null), "127.0.0.1");

        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start.plusDays(2), start.plusDays(8), null), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.LEAVE_OVERLAP);

        assertThat(leaveRequestRepository.count()).isEqualTo(1);
    }

    @Test
    void pastDateAndWeekendOnlyRangesAreRejected() {
        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, LocalDate.now().minusDays(1), LocalDate.now().plusDays(2), null),
                "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bugün veya ileri");

        LocalDate monday = nextMonday();
        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, monday.plusDays(5), monday.plusDays(6), null), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("iş günü bulunmuyor");

        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, monday, monday.minusDays(1), null), "127.0.0.1"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void leavePoliciesEnforceTypeSpecificLimits() {
        LocalDate start = nextMonday();

        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.SICK, start, start.plusDays(1), " "), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("açıklama zorunludur");

        // 31 working days: Monday + 42 calendar days is the next Monday after six full weeks.
        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start, start.plusDays(42), "Uzun izin"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("30 iş günü");

        assertThatThrownBy(() -> leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.OTHER, start, start, null), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("açıklama zorunludur");

        assertThat(leaveRequestRepository.count()).isZero();
    }

    @Test
    void pendingLeaveCanBeCancelledButFinalLeaveCannot() {
        LocalDate start = nextMonday();
        LeaveRequest leave = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start, start.plusDays(2), null), "127.0.0.1");

        leaveService.cancelLeave(leave.getId(), elif.getId(), "127.0.0.1");
        assertThat(leaveRequestRepository.findById(leave.getId()).orElseThrow().getStatus())
                .isEqualTo(LeaveStatus.CANCELLED);
        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.LEAVE_CANCELLED);

        assertThatThrownBy(() -> leaveService.cancelLeave(leave.getId(), elif.getId(), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_LEAVE_STATE);

        LeaveRequest second = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start.plusDays(7), start.plusDays(9), null), "127.0.0.1");
        leaveService.approveLeave(second.getId(), "admin", "127.0.0.1");
        assertThatThrownBy(() -> leaveService.cancelLeave(second.getId(), elif.getId(), "127.0.0.1"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void adminApprovalAndRejectionUpdateStateAndAudit() {
        LocalDate start = nextMonday();
        LeaveRequest first = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start, start.plusDays(2), null), "127.0.0.1");
        LeaveRequest second = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, start.plusDays(7), start.plusDays(9), null), "127.0.0.1");

        LeaveRequest approved = leaveService.approveLeave(first.getId(), "admin", "127.0.0.1");
        assertThat(approved.getStatus()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(approved.getReviewedBy().getUsername()).isEqualTo("admin");
        assertThat(approved.getReviewedAt()).isNotNull();

        LeaveRequest rejected = leaveService.rejectLeave(second.getId(), "admin", "127.0.0.1");
        assertThat(rejected.getStatus()).isEqualTo(LeaveStatus.REJECTED);

        assertThat(auditEventRepository.findAll())
                .extracting(event -> event.getType())
                .contains(AuditEventType.LEAVE_APPROVED, AuditEventType.LEAVE_REJECTED);

        assertThatThrownBy(() -> leaveService.approveLeave(first.getId(), "admin", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.INVALID_LEAVE_STATE);

        List<LeaveView> views = leaveService.findLeavesForEmployee(
                elif.getId(), null, PageRequest.of(0, 10)).getContent();
        assertThat(views).hasSize(2);
    }

    @Test
    void approvedLeaveCoveringTodayAppearsInTodayListAndAdminPaging() {
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(4);
        LeaveRequest leave = leaveService.requestLeave(elif.getId(),
                new LeaveRequestCommand(LeaveType.ANNUAL, today, end, "Bugün izin"), "127.0.0.1");
        leaveService.approveLeave(leave.getId(), "admin", "127.0.0.1");

        List<LeaveView> todayLeaves = leaveService.findTodayLeavesList(admin.getId(), today);
        assertThat(todayLeaves).hasSize(1);
        assertThat(todayLeaves.get(0).referenceNo()).isEqualTo(leave.getReferenceNo());
        assertThat(todayLeaves.get(0).employeeName()).isEqualTo("Elif Şahin");

        assertThat(leaveService.findTodayLeaves(admin.getId(), today, PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(1);
        assertThat(leaveService.countPendingForAdmin(admin.getId())).isZero();
        assertThat(leaveService.findLeavesForAdmin(
                admin.getId(), LeaveStatus.APPROVED, LeaveType.ANNUAL, PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(1);
        assertThat(leaveService.approvedDaysThisYear(elif.getId())).isEqualTo(leave.getDays());
    }

    private LocalDate nextMonday() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() != DayOfWeek.MONDAY) {
            date = date.plusDays(1);
        }
        return date;
    }
}
