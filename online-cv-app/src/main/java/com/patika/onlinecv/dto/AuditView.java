package com.patika.onlinecv.dto;

import java.time.LocalDateTime;

import com.patika.onlinecv.domain.enums.AuditEventType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Audit trail entry")
public record AuditView(
        Long id,
        AuditEventType type,
        String typeLabel,
        String actorUsername,
        Long userId,
        String userName,
        String message,
        String ipAddress,
        LocalDateTime createdAt
) {
}
