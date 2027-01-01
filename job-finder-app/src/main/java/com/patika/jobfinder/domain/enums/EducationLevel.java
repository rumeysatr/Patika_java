package com.patika.jobfinder.domain.enums;

/**
 * Education levels ordered from lowest to highest.
 */
public enum EducationLevel {

    PRIMARY("İlköğretim"),
    HIGH_SCHOOL("Lise"),
    ASSOCIATE("Ön Lisans"),
    BACHELOR("Lisans"),
    MASTER("Yüksek Lisans"),
    DOCTORATE("Doktora");

    private final String label;

    EducationLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isAtLeast(EducationLevel required) {
        return ordinal() >= required.ordinal();
    }
}
