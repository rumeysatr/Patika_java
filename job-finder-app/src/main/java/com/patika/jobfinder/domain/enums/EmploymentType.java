package com.patika.jobfinder.domain.enums;

/**
 * Employment type of a job posting.
 */
public enum EmploymentType {

    FULL_TIME("Tam Zamanlı"),
    PART_TIME("Yarı Zamanlı"),
    CONTRACT("Sözleşmeli"),
    INTERN("Stajyer");

    private final String label;

    EmploymentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
