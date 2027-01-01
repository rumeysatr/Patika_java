package com.patika.jobfinder.dto;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.AuditEventType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Audit trail entry")
public record AuditView(
        Long id,
        AuditEventType type,
        String typeLabel,
        String actorUsername,
        Long jobSeekerId,
        String jobSeekerName,
        String referenceNo,
        String message,
        String ipAddress,
        LocalDateTime createdAt
) {
}
