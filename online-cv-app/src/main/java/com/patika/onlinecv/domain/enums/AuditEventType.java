package com.patika.onlinecv.domain.enums;

/**
 * Types of audit events persisted in the database and written to logs/audit.log.
 */
public enum AuditEventType {

    REGISTER("Kayıt"),
    LOGIN_SUCCESS("Kullanıcı Girişi"),
    LOGIN_FAILED("Hatalı Giriş"),
    LOGIN_BLOCKED("Hesap Bloke Edildi"),
    ADMIN_LOGIN("İK Girişi"),
    CV_UPDATED("CV Güncelleme"),
    RETENTION_RENEWED("KVKK Süresi Yenileme"),
    CV_DOWNLOADED("CV İndirme"),
    USER_UNLOCKED("Bloke Kaldırma"),
    EXPORT("CSV Dışa Aktarma");

    private final String label;

    AuditEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFailure() {
        return this == LOGIN_FAILED || this == LOGIN_BLOCKED;
    }
}
