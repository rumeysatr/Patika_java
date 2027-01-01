package com.patika.hr.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Leave request row for employee and HR screens")
public record LeaveView(
        Long id,
        String referenceNo,
        Long employeeId,
        String employeeName,
        String departmentLabel,
        LeaveType type,
        String typeLabel,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        LeaveStatus status,
        String statusLabel,
        String reason,
        String reviewedByName,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt
) {
}
