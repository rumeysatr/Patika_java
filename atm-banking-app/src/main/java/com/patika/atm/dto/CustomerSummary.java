package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.atm.domain.enums.AccountStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Customer overview row used by the admin panel and REST API")
public record CustomerSummary(
        Long id,
        String fullName,
        String username,
        String email,
        BigDecimal balance,
        AccountStatus status,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
