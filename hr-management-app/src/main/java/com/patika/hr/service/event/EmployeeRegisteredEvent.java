package com.patika.hr.service.event;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;

public record EmployeeRegisteredEvent(
        LocalDateTime registeredAt,
        Long employeeId,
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
