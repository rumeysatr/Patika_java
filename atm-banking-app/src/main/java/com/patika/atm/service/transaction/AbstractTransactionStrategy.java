package com.patika.atm.service.transaction;

import java.math.BigDecimal;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.exception.ErrorCode;
import com.patika.atm.exception.ResourceNotFoundException;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.TransactionResult;

/**
 * Template Method implementation shared by all strategies: validate first, then apply.
 * Validation is guaranteed to run before any balance mutation, so a business exception
 * can never leave a partially applied transaction behind.
 */
public abstract class AbstractTransactionStrategy implements TransactionStrategy {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.01");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999.99");

    private final TransactionType type;
    protected final CustomerRepository customerRepository;
    protected final AccountTransactionRepository transactionRepository;
    protected final ReferenceGenerator referenceGenerator;

    protected AbstractTransactionStrategy(TransactionType type,
                                          CustomerRepository customerRepository,
                                          AccountTransactionRepository transactionRepository,
                                          ReferenceGenerator referenceGenerator) {
        this.type = type;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.referenceGenerator = referenceGenerator;
    }

    @Override
    public final TransactionResult execute(TransactionCommand command) {
        validate(command);
        return apply(command);
    }

    @Override
    public TransactionType type() {
        return type;
    }

    protected void validate(TransactionCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.VALIDATION, "İşlem bilgisi eksik.");
        }
        if (command.amount() == null || command.amount().compareTo(MIN_AMOUNT) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION, "Tutar en az 0,01 ₺ olmalıdır.");
        }
        if (command.amount().compareTo(MAX_AMOUNT) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION, "Tutar izin verilen üst sınırı aşıyor.");
        }
        if (command.amount().scale() > 2) {
            throw new BusinessException(ErrorCode.VALIDATION, "Tutar en fazla 2 ondalık basamak içerebilir.");
        }
    }

    protected abstract TransactionResult apply(TransactionCommand command);

    protected Customer lockCustomer(Long customerId) {
        return customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı: " + customerId));
    }

    protected void ensureActive(Customer customer) {
        if (customer.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ACCOUNT_BLOCKED,
                    "Hesabınız bloke durumda. Banka yöneticisi ile iletişime geçin.");
        }
    }

    protected String normalizedDescription(TransactionCommand command) {
        if (command.description() == null || command.description().isBlank()) {
            return type.getLabel();
        }
        String value = command.description().trim();
        return value.length() > 200 ? value.substring(0, 200) : value;
    }

    protected AccountTransaction saveTransaction(Customer source,
                                                 Customer target,
                                                 BigDecimal amount,
                                                 BigDecimal sourceBalanceAfter,
                                                 BigDecimal targetBalanceAfter,
                                                 String description,
                                                 String ipAddress,
                                                 String referenceNo) {
        AccountTransaction transaction = AccountTransaction.builder()
                .referenceNo(referenceNo)
                .type(type)
                .status(TransactionStatus.SUCCESS)
                .amount(amount)
                .sourceBalanceAfter(sourceBalanceAfter)
                .targetBalanceAfter(targetBalanceAfter)
                .sourceCustomer(source)
                .targetCustomer(target)
                .description(description)
                .ipAddress(ipAddress)
                .build();
        return transactionRepository.save(transaction);
    }
}
