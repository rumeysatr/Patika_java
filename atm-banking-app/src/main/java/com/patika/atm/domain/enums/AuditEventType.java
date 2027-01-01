package com.patika.atm.domain.enums;

/**
 * Types of audit events persisted in the database and written to the audit log file.
 */
public enum AuditEventType {

    REGISTER("Kayıt"),
    LOGIN_SUCCESS("Müşteri Girişi"),
    LOGIN_FAILED("Hatalı Giriş"),
    LOGIN_BLOCKED("Hesap Bloke Edildi"),
    ADMIN_LOGIN("Yönetici Girişi"),
    DEPOSIT_SUCCESS("Para Yatırma"),
    DEPOSIT_FAILED("Para Yatırma Hatası"),
    WITHDRAW_SUCCESS("Para Çekme"),
    WITHDRAW_FAILED("Para Çekme Hatası"),
    TRANSFER_SUCCESS("Havale"),
    TRANSFER_FAILED("Havale Hatası"),
    ACCOUNT_UNLOCKED("Bloke Kaldırma"),
    EXPORT("CSV Dışa Aktarma");

    private final String label;

    AuditEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFailure() {
        return name().endsWith("_FAILED") || this == LOGIN_BLOCKED;
    }
}
