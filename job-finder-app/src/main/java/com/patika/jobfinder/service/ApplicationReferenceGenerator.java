package com.patika.jobfinder.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Generates unique application references such as APP-20270101-7C2A9E4B1D.
 */
@Component
public class ApplicationReferenceGenerator {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public String next() {
        String randomPart = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase(Locale.ROOT);
        return "APP-" + LocalDate.now().format(DAY_FORMAT) + "-" + randomPart;
    }
}
