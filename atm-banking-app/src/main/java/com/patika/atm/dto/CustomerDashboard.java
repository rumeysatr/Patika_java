package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CustomerDashboard(
        Long customerId,
        String fullName,
        String username,
        BigDecimal balance,
        BigDecimal totalDeposited,
        BigDecimal totalWithdrawn,
        BigDecimal totalSent,
        BigDecimal totalReceived,
        long transactionCount,
        List<TransactionView> recentTransactions,
        LocalDateTime lastLoginAt,
        String lastLoginIp
) {
}
