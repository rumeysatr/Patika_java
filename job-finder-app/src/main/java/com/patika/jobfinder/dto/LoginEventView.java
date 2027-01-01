package com.patika.jobfinder.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Job seeker login event")
public record LoginEventView(
        Long auditId,
        Long jobSeekerId,
        String username,
        String fullName,
        String email,
        String ipAddress,
        LocalDateTime occurredAt
) {
}
