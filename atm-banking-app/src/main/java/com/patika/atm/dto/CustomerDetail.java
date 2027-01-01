package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.atm.domain.enums.AccountStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Full customer profile. The password is never returned in clear text or as a hash.")
public record CustomerDetail(
        Long id,
        String fullName,
        String username,
        String email,
        BigDecimal balance,
        AccountStatus status,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        String lastLoginIp,
        LocalDateTime createdAt,
        String maskedPassword,
        String adminUsername,
        String adminFullName,
        long transactionCount
) {
}
