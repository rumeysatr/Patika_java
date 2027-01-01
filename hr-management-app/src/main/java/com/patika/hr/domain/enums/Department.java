package com.patika.hr.domain.enums;

/**
 * Company departments used for employee records and payroll reports.
 */
public enum Department {

    ENGINEERING("Yazılım"),
    SALES("Satış"),
    MARKETING("Pazarlama"),
    FINANCE("Finans"),
    OPERATIONS("Operasyon"),
    HUMAN_RESOURCES("İnsan Kaynakları"),
    SUPPORT("Destek");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
