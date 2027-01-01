package com.patika.jobfinder.domain.enums;

/**
 * Military service status of a candidate.
 */
public enum MilitaryStatus {

    DONE("Yapıldı"),
    NOT_DONE("Yapılmadı"),
    DEFERRED("Tecilli"),
    EXEMPT("Muaf");

    private final String label;

    MilitaryStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean satisfiesRequirement() {
        return this == DONE || this == EXEMPT;
    }
}
