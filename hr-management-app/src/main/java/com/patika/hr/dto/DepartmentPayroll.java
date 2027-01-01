package com.patika.hr.dto;

import java.math.BigDecimal;

import com.patika.hr.domain.enums.Department;

public record DepartmentPayroll(
        Department department,
        String departmentLabel,
        long employeeCount,
        BigDecimal totalSalary,
        BigDecimal averageSalary,
        int sharePercent
) {
}
