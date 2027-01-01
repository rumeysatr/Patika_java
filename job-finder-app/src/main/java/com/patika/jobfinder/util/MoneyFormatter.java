package com.patika.jobfinder.util;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Formats money values in Turkish lira. Registered as the {@code money} bean for templates.
 */
@Component("money")
public class MoneyFormatter {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    public String format(BigDecimal amount) {
        return formatAmount(amount);
    }

    public static String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "₺0,00";
        }
        return String.format(TURKISH, "₺%,.2f", amount);
    }
}
