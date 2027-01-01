package com.patika.hr.dto;

import java.math.BigDecimal;
import java.util.List;

public record PayrollSummary(
        long employeeCount,
        BigDecimal totalMonthlyPayroll,
        BigDecimal averageSalary,
        BigDecimal minSalary,
        BigDecimal maxSalary,
        BigDecimal annualPayrollEstimate,
        List<DepartmentPayroll> departments,
        List<EmployeeSummary> topEarners
) {
}
