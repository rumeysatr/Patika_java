package com.patika.jobfinder.domain.enums;

/**
 * Job application lifecycle. Allowed transitions are kept on the enum so every service
 * applies the same rules.
 */
public enum ApplicationStatus {

    PENDING("Bekliyor"),
    REVIEWING("İnceleniyor"),
    ACCEPTED("Kabul Edildi"),
    REJECTED("Reddedildi"),
    WITHDRAWN("Geri Çekildi");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        if (this == PENDING) {
            return target == REVIEWING || target == ACCEPTED || target == REJECTED || target == WITHDRAWN;
        }
        if (this == REVIEWING) {
            return target == ACCEPTED || target == REJECTED || target == WITHDRAWN;
        }
        return false;
    }

    public boolean isActive() {
        return this == PENDING || this == REVIEWING;
    }

    public boolean isFinal() {
        return !isActive();
    }
}
