package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.atm.domain.enums.AuditEventType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Audit trail entry")
public record AuditView(
        Long id,
        AuditEventType type,
        String typeLabel,
        String actorUsername,
        Long customerId,
        String customerName,
        BigDecimal amount,
        String referenceNo,
        String message,
        String ipAddress,
        LocalDateTime createdAt
) {
}
