package com.patika.jobfinder.domain.enums;

/**
 * Types of audit events persisted in the database and written to logs/audit.log.
 */
public enum AuditEventType {

    REGISTER("Kayıt"),
    LOGIN_SUCCESS("İş Arayan Girişi"),
    LOGIN_FAILED("Hatalı Giriş"),
    LOGIN_BLOCKED("Hesap Bloke Edildi"),
    ADMIN_LOGIN("Şirket Girişi"),
    PROFILE_UPDATED("Profil Güncelleme"),
    JOB_SEEKER_UNLOCKED("Bloke Kaldırma"),
    POSTING_CREATED("İlan Oluşturma"),
    POSTING_UPDATED("İlan Güncelleme"),
    POSTING_CLOSED("İlan Kapatma"),
    POSTING_REOPENED("İlan Yeniden Açma"),
    APPLICATION_SUBMITTED("Başvuru"),
    APPLICATION_STATUS_CHANGED("Başvuru Durumu"),
    APPLICATION_WITHDRAWN("Başvuru Geri Çekme"),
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
