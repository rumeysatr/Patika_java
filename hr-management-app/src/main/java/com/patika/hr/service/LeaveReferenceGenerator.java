package com.patika.hr.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Generates unique leave references such as LV-20270101-7C2A9E4B1D.
 */
@Component
public class LeaveReferenceGenerator {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public String next() {
        String randomPart = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase(Locale.ROOT);
        return "LV-" + LocalDate.now().format(DAY_FORMAT) + "-" + randomPart;
    }
}
