package com.patika.hr.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;

/**
 * CSV row for an employee. Deliberately contains no password or password hash.
 */
public record EmployeeFileRecord(
        LocalDateTime createdAt,
        Long id,
        String username,
        String fullName,
        String email,
        Department department,
        String position,
        EmploymentType employmentType,
        BigDecimal salary,
        LocalDate hireDate,
        AccountStatus accountStatus
) {
}
