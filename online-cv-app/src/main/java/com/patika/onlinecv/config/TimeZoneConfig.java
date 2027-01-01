package com.patika.onlinecv.config;

import java.util.TimeZone;

import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * Keeps date/time computations (KVKK retention boundaries, today's logins, log files) in the
 * owner's timezone even when the JVM runs elsewhere.
 */
@Configuration
public class TimeZoneConfig {

    @PostConstruct
    void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Istanbul"));
    }
}
