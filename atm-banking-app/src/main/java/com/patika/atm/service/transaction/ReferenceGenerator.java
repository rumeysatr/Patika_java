package com.patika.atm.service.transaction;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Generates unique, human-readable transaction references such as TRX-20270101-9F3A1C2B7D.
 */
@Component
public class ReferenceGenerator {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public String next() {
        String randomPart = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase(Locale.ROOT);
        return "TRX-" + LocalDate.now().format(DAY_FORMAT) + "-" + randomPart;
    }
}
