package com.patika.atm.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboard(
        long customerCount,
        BigDecimal totalBalance,
        long todayLoginCount,
        BigDecimal todayVolume,
        long todayTransactionCount,
        List<DailyVolume> weeklySeries,
        List<CustomerSummary> topCustomers,
        List<TransactionView> recentTransactions,
        List<LoginEventView> todayLogins
) {
}
