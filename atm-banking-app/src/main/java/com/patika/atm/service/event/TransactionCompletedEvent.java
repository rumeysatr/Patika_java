package com.patika.atm.service.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.atm.domain.enums.TransactionType;

public record TransactionCompletedEvent(
        LocalDateTime occurredAt,
        String referenceNo,
        TransactionType type,
        BigDecimal amount,
        String sourceUsername,
        String targetUsername,
        BigDecimal sourceBalanceAfter,
        BigDecimal targetBalanceAfter,
        String description
) {
}
