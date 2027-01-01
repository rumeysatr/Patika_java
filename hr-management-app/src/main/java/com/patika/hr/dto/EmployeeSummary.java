package com.patika.hr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Employee row used by the HR panel and REST API")
public record EmployeeSummary(
        Long id,
        String fullName,
        String username,
        String email,
        Department department,
        String departmentLabel,
        String position,
        EmploymentType employmentType,
        String employmentTypeLabel,
        BigDecimal salary,
        LocalDate hireDate,
        AccountStatus accountStatus,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
