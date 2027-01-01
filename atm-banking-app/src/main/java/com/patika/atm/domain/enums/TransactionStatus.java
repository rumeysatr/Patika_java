package com.patika.atm.domain.enums;

/**
 * Persisted transaction outcome.
 */
public enum TransactionStatus {

    SUCCESS("Başarılı"),
    FAILED("Başarısız");

    private final String label;

    TransactionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
