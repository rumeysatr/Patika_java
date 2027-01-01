package com.patika.hr.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Employee login event")
public record LoginEventView(
        Long auditId,
        Long employeeId,
        String username,
        String fullName,
        String email,
        String ipAddress,
        LocalDateTime occurredAt
) {
}
