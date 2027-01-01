package com.patika.atm.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CSV row for a customer. Deliberately contains no password or password hash.
 */
public record CustomerFileRecord(
        LocalDateTime createdAt,
        Long id,
        String username,
        String fullName,
        String email,
        String status,
        BigDecimal balance
) {
}
