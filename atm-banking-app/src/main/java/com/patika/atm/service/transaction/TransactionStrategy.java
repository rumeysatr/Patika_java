package com.patika.atm.service.transaction;

import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.TransactionResult;

/**
 * Strategy interface for banking operations. New operation types can be added by
 * implementing this interface without changing the banking facade (Open/Closed Principle).
 */
public interface TransactionStrategy {

    TransactionType type();

    TransactionResult execute(TransactionCommand command);
}
