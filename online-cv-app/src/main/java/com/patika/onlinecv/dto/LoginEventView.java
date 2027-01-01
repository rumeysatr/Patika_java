package com.patika.onlinecv.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "CV user login event")
public record LoginEventView(
        Long auditId,
        Long userId,
        String username,
        String fullName,
        String email,
        String ipAddress,
        LocalDateTime occurredAt
) {
}
