package com.patika.atm.service.result;

import java.math.BigDecimal;

import com.patika.atm.domain.enums.TransactionType;

/**
 * Outcome of a successful banking operation. Carries denormalized names and balances so
 * callers can render a receipt or write an audit record without reloading entities.
 */
public record TransactionResult(
        TransactionType type,
        String referenceNo,
        BigDecimal amount,
        BigDecimal sourceBalanceAfter,
        BigDecimal targetBalanceAfter,
        Long sourceCustomerId,
        String sourceUsername,
        String sourceFullName,
        Long targetCustomerId,
        String targetUsername,
        String targetFullName,
        String description,
        String message
) {

    public boolean hasTarget() {
        return targetCustomerId != null;
    }
}
