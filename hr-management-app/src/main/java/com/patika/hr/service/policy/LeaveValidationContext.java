package com.patika.hr.service.policy;

import java.time.LocalDate;

import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.LeaveType;

/**
 * Input for a leave policy check.
 */
public record LeaveValidationContext(
        Employee employee,
        LeaveType type,
        LocalDate startDate,
        LocalDate endDate,
        int workingDays,
        String reason
) {
}
