package com.patika.hr.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.dto.AdminDashboard;
import com.patika.hr.dto.EmployeeDashboard;
import com.patika.hr.dto.LeaveView;
import com.patika.hr.exception.ResourceNotFoundException;
import com.patika.hr.repository.EmployeeRepository;

/**
 * Builds dashboard read models for employees and the HR admin.
 */
@Service
public class DashboardService {

    private static final int RECENT_LEAVE_LIMIT = 5;

    private final EmployeeRepository employeeRepository;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final AuditService auditService;
    private final ViewMapper viewMapper;

    public DashboardService(EmployeeRepository employeeRepository,
                            LeaveService leaveService,
                            PayrollService payrollService,
                            AuditService auditService,
                            ViewMapper viewMapper) {
        this.employeeRepository = employeeRepository;
        this.leaveService = leaveService;
        this.payrollService = payrollService;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public EmployeeDashboard employeeDashboard(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışan bulunamadı: " + employeeId));

        long pending = leaveService.countPendingForEmployee(employeeId);
        long approvedDays = leaveService.approvedDaysThisYear(employeeId);
        long totalLeaves = leaveService.countTotalForEmployee(employeeId);
        List<LeaveView> recentLeaves = leaveService.recentForEmployee(employeeId, RECENT_LEAVE_LIMIT);

        return new EmployeeDashboard(
                employee.getId(),
                employee.getFullName(),
                employee.getUsername(),
                employee.getDepartment().getLabel(),
                employee.getPosition(),
                employee.getEmploymentType().getLabel(),
                employee.getSalary(),
                employee.getHireDate(),
                viewMapper.yearsOfService(employee.getHireDate()),
                pending,
                approvedDays,
                totalLeaves,
                recentLeaves,
                employee.getLastLoginAt(),
                employee.getLastLoginIp());
    }

    @Transactional(readOnly = true)
    public AdminDashboard adminDashboard(Long adminId) {
        List<Employee> employees = employeeRepository.findAllByAdminIdOrderById(adminId);
        long employeeCount = employees.size();
        long activeCount = employees.stream()
                .filter(employee -> employee.getAccountStatus() == AccountStatus.ACTIVE)
                .count();
        long blockedCount = employeeCount - activeCount;

        BigDecimal totalPayroll = employees.stream()
                .map(Employee::getSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal averageSalary = employeeCount == 0
                ? BigDecimal.ZERO.setScale(2)
                : totalPayroll.divide(BigDecimal.valueOf(employeeCount), 2, RoundingMode.HALF_UP);

        long pendingLeaves = leaveService.countPendingForAdmin(adminId);
        List<LeaveView> todayLeaves = leaveService.findTodayLeavesList(adminId, LocalDate.now());
        long todayLoginCount = auditService.countTodayEmployeeLogins();
        List<LeaveView> recentLeaves = leaveService.recentForAdmin(adminId, RECENT_LEAVE_LIMIT);

        return new AdminDashboard(
                employeeCount,
                activeCount,
                blockedCount,
                totalPayroll,
                averageSalary,
                pendingLeaves,
                todayLeaves.size(),
                todayLoginCount,
                payrollService.summary(adminId).departments(),
                recentLeaves,
                todayLeaves.stream().limit(RECENT_LEAVE_LIMIT).toList());
    }
}
