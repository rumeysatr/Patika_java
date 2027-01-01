package com.patika.hr.domain.enums;

/**
 * Leave request lifecycle. Allowed transitions are kept on the enum so every service
 * applies the same rules.
 */
public enum LeaveStatus {

    PENDING("Bekliyor"),
    APPROVED("Onaylandı"),
    REJECTED("Reddedildi"),
    CANCELLED("İptal Edildi");

    private final String label;

    LeaveStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean canTransitionTo(LeaveStatus target) {
        if (this != PENDING) {
            return false;
        }
        return target == APPROVED || target == REJECTED || target == CANCELLED;
    }

    public boolean isPending() {
        return this == PENDING;
    }

    public boolean isFinal() {
        return !isPending();
    }
}
