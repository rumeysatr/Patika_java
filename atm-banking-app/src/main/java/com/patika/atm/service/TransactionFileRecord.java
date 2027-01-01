package com.patika.atm.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CSV row for a completed transaction.
 */
public record TransactionFileRecord(
        LocalDateTime createdAt,
        String referenceNo,
        String type,
        String status,
        BigDecimal amount,
        String sourceUsername,
        String targetUsername,
        BigDecimal sourceBalanceAfter,
        BigDecimal targetBalanceAfter,
        String description
) {
}
