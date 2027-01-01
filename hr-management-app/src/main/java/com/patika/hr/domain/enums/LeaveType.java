package com.patika.hr.domain.enums;

/**
 * Types of leave employees can request.
 */
public enum LeaveType {

    ANNUAL("Yıllık İzin"),
    SICK("Sağlık İzni"),
    UNPAID("Ücretsiz İzin"),
    PARENTAL("Ebeveyn İzni"),
    OTHER("Diğer İzin");

    private final String label;

    LeaveType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
