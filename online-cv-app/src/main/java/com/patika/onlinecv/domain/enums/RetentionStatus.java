package com.patika.onlinecv.domain.enums;

import java.time.LocalDate;

/**
 * Derived KVKK retention state of a CV. ACTIVE means more than 30 days left; EXPIRING_SOON means
 * the retention date is within the next 30 days (today included); EXPIRED means the date has passed.
 */
public enum RetentionStatus {

    ACTIVE("Geçerli"),
    EXPIRING_SOON("30 gün içinde dolacak"),
    EXPIRED("Süresi doldu");

    private static final int EXPIRING_DAYS = 30;

    private final String label;

    RetentionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isExpired() {
        return this == EXPIRED;
    }

    public static RetentionStatus from(LocalDate retentionUntil, LocalDate today) {
        if (retentionUntil == null) {
            return EXPIRED;
        }
        if (retentionUntil.isBefore(today)) {
            return EXPIRED;
        }
        if (!retentionUntil.isAfter(today.plusDays(EXPIRING_DAYS))) {
            return EXPIRING_SOON;
        }
        return ACTIVE;
    }
}
