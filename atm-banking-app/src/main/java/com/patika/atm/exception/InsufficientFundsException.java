package com.patika.atm.exception;

import java.math.BigDecimal;

import com.patika.atm.util.MoneyFormatter;

/**
 * Thrown when a withdrawal or transfer exceeds the available balance.
 */
public class InsufficientFundsException extends BusinessException {

    public InsufficientFundsException(BigDecimal available, BigDecimal requested) {
        super(ErrorCode.INSUFFICIENT_FUNDS,
                "Yetersiz bakiye. Kullanılabilir bakiye: " + MoneyFormatter.formatAmount(available)
                        + ", istenen tutar: " + MoneyFormatter.formatAmount(requested) + ".");
    }
}
