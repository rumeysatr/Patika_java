package com.patika.hr.service.event;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;

public record LeaveChangedEvent(
        LocalDateTime occurredAt,
        String referenceNo,
        String employeeUsername,
        LeaveType type,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        LeaveStatus status,
        String reason
) {
}
