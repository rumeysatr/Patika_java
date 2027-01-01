package com.patika.hr.web.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.dto.AdminDashboard;
import com.patika.hr.dto.AuditView;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.EmployeeSummary;
import com.patika.hr.dto.LeaveView;
import com.patika.hr.dto.LoginEventView;
import com.patika.hr.dto.PageResponse;
import com.patika.hr.dto.PayrollSummary;
import com.patika.hr.security.AccountUserDetails;
import com.patika.hr.service.AuditService;
import com.patika.hr.service.DashboardService;
import com.patika.hr.service.EmployeeService;
import com.patika.hr.service.LeaveService;
import com.patika.hr.service.PayrollService;
import com.patika.hr.util.PagingUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin API", description = "Read-only reporting endpoints for the HR administrator")
public class AdminApiController {

    private final DashboardService dashboardService;
    private final EmployeeService employeeService;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final AuditService auditService;

    public AdminApiController(DashboardService dashboardService,
                              EmployeeService employeeService,
                              LeaveService leaveService,
                              PayrollService payrollService,
                              AuditService auditService) {
        this.dashboardService = dashboardService;
        this.employeeService = employeeService;
        this.leaveService = leaveService;
        this.payrollService = payrollService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "HR dashboard metrics",
            description = "Employee counts, monthly payroll, pending leaves, today's leaves and department payroll.")
    public AdminDashboard dashboard(@AuthenticationPrincipal AccountUserDetails principal) {
        return dashboardService.adminDashboard(principal.getId());
    }

    @GetMapping("/employees")
    @Operation(summary = "List or search employees",
            description = "Paged employee list with optional text, department and account status filters.")
    public PageResponse<EmployeeSummary> employees(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size: 5, 10, 20 or 50") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Optional search text") @RequestParam(required = false) String query,
            @Parameter(description = "Optional department filter") @RequestParam(required = false) Department department,
            @Parameter(description = "Optional account status filter") @RequestParam(required = false) AccountStatus status) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.by(Sort.Direction.ASC, "id"));
        return PageResponse.from(employeeService.findEmployeeViews(
                principal.getId(), query, department, status, pageable));
    }

    @GetMapping("/employees/{id}")
    @Operation(summary = "Employee detail", description = "Profile, salary, leave summary. Password is always masked.")
    public EmployeeDetail employee(@PathVariable Long id) {
        return employeeService.getEmployeeDetail(id);
    }

    @GetMapping("/employees/{id}/leaves")
    @Operation(summary = "Employee leave history", description = "Paged leave history for one employee.")
    public PageResponse<LeaveView> employeeLeaves(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) LeaveStatus status) {
        employeeService.getEmployeeDetail(id);
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(leaveService.findLeavesForEmployee(id, status, pageable));
    }

    @GetMapping("/leaves")
    @Operation(summary = "Leave requests", description = "Paged leave requests with status and type filters.")
    public PageResponse<LeaveView> leaves(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Parameter(description = "Optional leave status filter") @RequestParam(required = false) LeaveStatus status,
            @Parameter(description = "Optional leave type filter") @RequestParam(required = false) LeaveType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(leaveService.findLeavesForAdmin(principal.getId(), status, type, pageable));
    }

    @GetMapping("/leaves/today")
    @Operation(summary = "Employees on leave today", description = "Approved leave requests covering today.")
    public PageResponse<LeaveView> todayLeaves(
            @AuthenticationPrincipal AccountUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(leaveService.findTodayLeaves(principal.getId(), java.time.LocalDate.now(), pageable));
    }

    @GetMapping("/payroll/summary")
    @Operation(summary = "Payroll summary", description = "Monthly payroll totals, averages and department breakdown.")
    public PayrollSummary payrollSummary(@AuthenticationPrincipal AccountUserDetails principal) {
        return payrollService.summary(principal.getId());
    }

    @GetMapping("/logins/today")
    @Operation(summary = "Today's employee logins", description = "Employees who authenticated since midnight.")
    public PageResponse<LoginEventView> todayLogins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findTodayEmployeeLogins(pageable));
    }

    @GetMapping("/audits")
    @Operation(summary = "Audit trail", description = "Paged audit events, optionally filtered by event type.")
    public PageResponse<AuditView> audits(
            @Parameter(description = "Optional audit event type filter") @RequestParam(required = false) AuditEventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findAudits(type, pageable));
    }
}
