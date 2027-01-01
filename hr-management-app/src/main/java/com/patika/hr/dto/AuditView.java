package com.patika.hr.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.hr.domain.enums.AuditEventType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Audit trail entry")
public record AuditView(
        Long id,
        AuditEventType type,
        String typeLabel,
        String actorUsername,
        Long employeeId,
        String employeeName,
        BigDecimal amount,
        String referenceNo,
        String message,
        String ipAddress,
        LocalDateTime createdAt
) {
}
