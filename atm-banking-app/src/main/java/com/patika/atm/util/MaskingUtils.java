package com.patika.atm.util;

/**
 * Helpers for masking personal data before writing it to logs or audit messages.
 * Passwords are never handled here: they are hashed with BCrypt and never logged.
 */
public final class MaskingUtils {

    private MaskingUtils() {
    }

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "-";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        String local = email.substring(0, at);
        String domain = email.substring(at);
        String visible = local.length() <= 1 ? local : local.substring(0, 1);
        return visible + "***" + domain;
    }

    public static String maskUsername(String username) {
        if (username == null || username.isBlank()) {
            return "-";
        }
        if (username.length() <= 2) {
            return "***";
        }
        return username.charAt(0) + "***" + username.charAt(username.length() - 1);
    }

    public static String sanitizeForLog(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\r', ' ').replace('\n', ' ').trim();
    }
}
