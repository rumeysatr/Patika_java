package com.patika.hr.service;

import java.time.LocalDate;
import java.time.Period;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.AuditEvent;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.dto.AuditView;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.EmployeeSummary;
import com.patika.hr.dto.LeaveView;
import com.patika.hr.dto.LoginEventView;

/**
 * Maps entities to read models. Must be called inside an active transaction when lazy
 * associations (employee.admin, leave.employee, leave.reviewedBy) are accessed.
 */
@Component
public class ViewMapper {

    public static final String MASKED_PASSWORD = "••••••••";

    public EmployeeSummary toEmployeeSummary(Employee employee) {
        return new EmployeeSummary(
                employee.getId(),
                employee.getFullName(),
                employee.getUsername(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getDepartment().getLabel(),
                employee.getPosition(),
                employee.getEmploymentType(),
                employee.getEmploymentType().getLabel(),
                employee.getSalary(),
                employee.getHireDate(),
                employee.getAccountStatus(),
                employee.getAccountStatus().getLabel(),
                employee.getFailedLoginAttempts(),
                employee.getLastLoginAt(),
                employee.getCreatedAt());
    }

    public EmployeeDetail toEmployeeDetail(Employee employee,
                                           long pendingLeaveCount,
                                           long approvedLeaveDaysThisYear,
                                           long totalLeaveCount,
                                           int yearsOfService) {
        Admin admin = employee.getAdmin();
        return new EmployeeDetail(
                employee.getId(),
                employee.getFullName(),
                employee.getUsername(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getDepartment().getLabel(),
                employee.getPosition(),
                employee.getEmploymentType(),
                employee.getEmploymentType().getLabel(),
                employee.getSalary(),
                employee.getHireDate(),
                employee.getAccountStatus(),
                employee.getAccountStatus().getLabel(),
                employee.getFailedLoginAttempts(),
                employee.getLastLoginAt(),
                employee.getLastLoginIp(),
                employee.getCreatedAt(),
                MASKED_PASSWORD,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getFullName() : null,
                yearsOfService,
                pendingLeaveCount,
                approvedLeaveDaysThisYear,
                totalLeaveCount);
    }

    public LeaveView toLeaveView(LeaveRequest leave) {
        Employee employee = leave.getEmployee();
        Admin reviewer = leave.getReviewedBy();
        return new LeaveView(
                leave.getId(),
                leave.getReferenceNo(),
                employee != null ? employee.getId() : null,
                employee != null ? employee.getFullName() : "-",
                employee != null && employee.getDepartment() != null ? employee.getDepartment().getLabel() : "-",
                leave.getType(),
                leave.getType().getLabel(),
                leave.getStartDate(),
                leave.getEndDate(),
                leave.getDays(),
                leave.getStatus(),
                leave.getStatus().getLabel(),
                leave.getReason(),
                reviewer != null ? reviewer.getFullName() : null,
                leave.getReviewedAt(),
                leave.getCreatedAt());
    }

    public AuditView toAuditView(AuditEvent event) {
        Employee employee = event.getEmployee();
        return new AuditView(
                event.getId(),
                event.getType(),
                event.getType().getLabel(),
                event.getActorUsername(),
                employee != null ? employee.getId() : null,
                employee != null ? employee.getFullName() : null,
                event.getAmount(),
                event.getReferenceNo(),
                event.getMessage(),
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public LoginEventView toLoginEventView(AuditEvent event) {
        Employee employee = event.getEmployee();
        return new LoginEventView(
                event.getId(),
                employee != null ? employee.getId() : null,
                event.getActorUsername(),
                employee != null ? employee.getFullName() : null,
                employee != null ? employee.getEmail() : null,
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public EmployeeFileRecord toEmployeeFileRecord(Employee employee) {
        return new EmployeeFileRecord(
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
                employee.getAccountStatus());
    }

    public LeaveFileRecord toLeaveFileRecord(LeaveRequest leave) {
        return new LeaveFileRecord(
                leave.getCreatedAt(),
                leave.getReferenceNo(),
                leave.getEmployee() != null ? leave.getEmployee().getUsername() : "",
                leave.getType(),
                leave.getStartDate(),
                leave.getEndDate(),
                leave.getDays(),
                leave.getStatus(),
                leave.getReason());
    }

    public int yearsOfService(LocalDate hireDate) {
        if (hireDate == null) {
            return 0;
        }
        int years = Period.between(hireDate, LocalDate.now()).getYears();
        return Math.max(years, 0);
    }
}
