package com.patika.atm.service.event;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.service.CustomerFileRecord;
import com.patika.atm.service.FileStorageService;
import com.patika.atm.service.TransactionFileRecord;

/**
 * Observer of domain events. After the database transaction commits, the same customer or
 * transaction is appended to the CSV files. File IO therefore never affects the DB commit.
 */
@Component
public class FilePersistenceListener {

    private static final Logger log = LoggerFactory.getLogger(FilePersistenceListener.class);

    private final FileStorageService fileStorageService;

    public FilePersistenceListener(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCustomerRegistered(CustomerRegisteredEvent event) {
        fileStorageService.appendCustomerRecord(new CustomerFileRecord(
                event.registeredAt(),
                event.customerId(),
                event.username(),
                event.fullName(),
                event.email(),
                AccountStatus.ACTIVE.name(),
                BigDecimal.ZERO));
        log.debug("Customer written to CSV after commit: id={}", event.customerId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onTransactionCompleted(TransactionCompletedEvent event) {
        fileStorageService.appendTransactionRecord(new TransactionFileRecord(
                event.occurredAt(),
                event.referenceNo(),
                event.type().name(),
                TransactionStatus.SUCCESS.name(),
                event.amount(),
                event.sourceUsername(),
                event.targetUsername(),
                event.sourceBalanceAfter(),
                event.targetBalanceAfter(),
                event.description()));
        log.debug("Transaction written to CSV after commit: ref={}", event.referenceNo());
    }
}
