package com.patika.hr.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboard(
        long employeeCount,
        long activeCount,
        long blockedCount,
        BigDecimal totalMonthlyPayroll,
        BigDecimal averageSalary,
        long pendingLeaveCount,
        long onLeaveTodayCount,
        long todayLoginCount,
        List<DepartmentPayroll> departmentPayroll,
        List<LeaveView> recentLeaves,
        List<LeaveView> todayLeaves
) {
}
