package com.patika.atm.service.command;

import java.math.BigDecimal;

/**
 * Input for every money movement. {@code targetUsername} is only used by transfers.
 */
public record TransactionCommand(
        Long customerId,
        String targetUsername,
        BigDecimal amount,
        String description,
        String ipAddress
) {

    public static TransactionCommand deposit(Long customerId, BigDecimal amount, String description, String ipAddress) {
        return new TransactionCommand(customerId, null, amount, description, ipAddress);
    }

    public static TransactionCommand withdraw(Long customerId, BigDecimal amount, String description, String ipAddress) {
        return new TransactionCommand(customerId, null, amount, description, ipAddress);
    }

    public static TransactionCommand transfer(Long customerId, String targetUsername, BigDecimal amount,
                                              String description, String ipAddress) {
        return new TransactionCommand(customerId, targetUsername, amount, description, ipAddress);
    }
}
