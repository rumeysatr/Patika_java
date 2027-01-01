package com.patika.jobfinder.domain.enums;

/**
 * Professional fields used by candidate profiles and job postings.
 */
public enum JobField {

    SOFTWARE("Yazılım"),
    DATA("Veri"),
    PRODUCT("Ürün"),
    DESIGN("Tasarım"),
    SALES("Satış"),
    MARKETING("Pazarlama"),
    FINANCE("Finans"),
    HUMAN_RESOURCES("İnsan Kaynakları"),
    OPERATIONS("Operasyon"),
    SUPPORT("Destek");

    private final String label;

    JobField(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
