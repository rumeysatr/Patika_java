package com.patika.onlinecv.domain.enums;

import java.time.LocalDate;

/**
 * KVKK retention period choices offered to users. The concrete end date is stored on the CV.
 */
public enum CvRetentionPeriod {

    SIX_MONTHS(6, "6 ay"),
    ONE_YEAR(12, "1 yıl"),
    TWO_YEARS(24, "2 yıl"),
    THREE_YEARS(36, "3 yıl");

    private final int months;
    private final String label;

    CvRetentionPeriod(int months, String label) {
        this.months = months;
        this.label = label;
    }

    public int getMonths() {
        return months;
    }

    public String getLabel() {
        return label;
    }

    public LocalDate calculateUntil(LocalDate from) {
        return from.plusMonths(months);
    }
}
