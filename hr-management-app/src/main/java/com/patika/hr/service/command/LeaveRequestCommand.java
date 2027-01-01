package com.patika.hr.service.command;

import java.time.LocalDate;

import com.patika.hr.domain.enums.LeaveType;

public record LeaveRequestCommand(
        LeaveType type,
        LocalDate startDate,
        LocalDate endDate,
        String reason
) {
}
