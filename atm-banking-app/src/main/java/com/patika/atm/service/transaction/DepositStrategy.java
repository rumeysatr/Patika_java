package com.patika.atm.service.transaction;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.TransactionResult;
import com.patika.atm.util.MoneyFormatter;

@Component
public class DepositStrategy extends AbstractTransactionStrategy {

    public DepositStrategy(CustomerRepository customerRepository,
                           AccountTransactionRepository transactionRepository,
                           ReferenceGenerator referenceGenerator) {
        super(TransactionType.DEPOSIT, customerRepository, transactionRepository, referenceGenerator);
    }

    @Override
    protected TransactionResult apply(TransactionCommand command) {
        Customer source = lockCustomer(command.customerId());
        ensureActive(source);

        BigDecimal newBalance = source.getBalance().add(command.amount());
        source.setBalance(newBalance);
        customerRepository.save(source);

        String referenceNo = referenceGenerator.next();
        String description = normalizedDescription(command);
        saveTransaction(source, null, command.amount(), newBalance, null,
                description, command.ipAddress(), referenceNo);

        String message = MoneyFormatter.formatAmount(command.amount())
                + " hesabınıza yatırıldı. Yeni bakiye: " + MoneyFormatter.formatAmount(newBalance) + ".";
        return new TransactionResult(TransactionType.DEPOSIT, referenceNo, command.amount(), newBalance, null,
                source.getId(), source.getUsername(), source.getFullName(),
                null, null, null, description, message);
    }
}
