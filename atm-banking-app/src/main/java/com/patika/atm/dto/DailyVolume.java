package com.patika.atm.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyVolume(
        LocalDate date,
        BigDecimal amount,
        long transactionCount,
        int barPercent
) {
}
