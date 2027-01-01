package com.patika.atm.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Customer login event shown to the bank administrator")
public record LoginEventView(
        Long auditId,
        Long customerId,
        String username,
        String fullName,
        String email,
        String ipAddress,
        LocalDateTime occurredAt
) {
}
