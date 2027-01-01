package com.patika.hr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record EmployeeDashboard(
        Long employeeId,
        String fullName,
        String username,
        String departmentLabel,
        String position,
        String employmentTypeLabel,
        BigDecimal salary,
        LocalDate hireDate,
        int yearsOfService,
        long pendingLeaveCount,
        long approvedLeaveDaysThisYear,
        long totalLeaveCount,
        List<LeaveView> recentLeaves,
        LocalDateTime lastLoginAt,
        String lastLoginIp
) {
}
