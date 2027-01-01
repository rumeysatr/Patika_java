package com.patika.atm.domain.enums;

/**
 * Banking operations supported by the ATM application.
 */
public enum TransactionType {

    DEPOSIT("Para Yatırma"),
    WITHDRAW("Para Çekme"),
    TRANSFER("Havale");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTransfer() {
        return this == TRANSFER;
    }
}
