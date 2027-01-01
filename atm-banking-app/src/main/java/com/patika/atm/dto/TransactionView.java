package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Transaction row shaped for a specific viewer (customer or admin)")
public record TransactionView(
        Long id,
        String referenceNo,
        TransactionType type,
        String typeLabel,
        @Schema(description = "IN for money received, OUT for money sent, null for an admin view",
                allowableValues = {"IN", "OUT"})
        String direction,
        BigDecimal amount,
        BigDecimal signedAmount,
        BigDecimal balanceAfter,
        String counterparty,
        String description,
        TransactionStatus status,
        String statusLabel,
        LocalDateTime createdAt,
        Long sourceCustomerId,
        String sourceName,
        Long targetCustomerId,
        String targetName
) {
}
