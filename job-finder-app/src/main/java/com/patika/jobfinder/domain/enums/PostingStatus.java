package com.patika.jobfinder.domain.enums;

/**
 * Publication status of a job posting.
 */
public enum PostingStatus {

    OPEN("Açık"),
    CLOSED("Kapalı");

    private final String label;

    PostingStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isOpen() {
        return this == OPEN;
    }
}
