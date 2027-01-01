package com.patika.hr.domain.enums;

/**
 * Employee login account status. The account is blocked after three failed login attempts.
 */
public enum AccountStatus {

    ACTIVE("Aktif"),
    BLOCKED("Bloke");

    private final String label;

    AccountStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == ACTIVE;
    }
}
