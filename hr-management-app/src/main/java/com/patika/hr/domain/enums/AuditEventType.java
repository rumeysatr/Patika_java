package com.patika.hr.domain.enums;

/**
 * Types of audit events persisted in the database and written to logs/audit.log.
 */
public enum AuditEventType {

    REGISTER("Kayıt"),
    LOGIN_SUCCESS("Çalışan Girişi"),
    LOGIN_FAILED("Hatalı Giriş"),
    LOGIN_BLOCKED("Hesap Bloke Edildi"),
    ADMIN_LOGIN("Yönetici Girişi"),
    EMPLOYEE_UPDATED("Çalışan Güncelleme"),
    SALARY_UPDATED("Maaş Güncelleme"),
    EMPLOYEE_UNLOCKED("Bloke Kaldırma"),
    LEAVE_REQUESTED("İzin Talebi"),
    LEAVE_APPROVED("İzin Onayı"),
    LEAVE_REJECTED("İzin Reddi"),
    LEAVE_CANCELLED("İzin İptali"),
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
