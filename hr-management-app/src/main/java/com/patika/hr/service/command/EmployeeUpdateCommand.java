package com.patika.hr.service.command;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;

public record EmployeeUpdateCommand(
        Long employeeId,
        String fullName,
        String email,
        Department department,
        String position,
        EmploymentType employmentType,
        BigDecimal salary,
        LocalDate hireDate
) {
}
