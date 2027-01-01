package com.patika.onlinecv.domain.enums;

/**
 * CV scoring perspectives shown on the dashboard and HR detail page.
 */
public enum CvScoreType {

    STRENGTH("CV Gücü"),
    COMPLETENESS("Profil Tamamlama");

    private final String label;

    CvScoreType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
