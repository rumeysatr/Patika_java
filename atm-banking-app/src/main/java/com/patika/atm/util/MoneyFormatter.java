package com.patika.atm.util;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Formats money values in Turkish lira. Registered as the {@code money} bean so templates
 * can call {@code ${@money.format(value)}}.
 */
@Component("money")
public class MoneyFormatter {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    public String format(BigDecimal amount) {
        return formatAmount(amount);
    }

    public String formatSigned(BigDecimal amount) {
        if (amount == null) {
            return formatAmount(BigDecimal.ZERO);
        }
        if (amount.signum() < 0) {
            return "−" + formatAmount(amount.abs());
        }
        return "+" + formatAmount(amount);
    }

    public static String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "₺0,00";
        }
        return String.format(TURKISH, "₺%,.2f", amount);
    }
}
