package com.patika.atm.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.event.TransactionCompletedEvent;
import com.patika.atm.service.result.TransactionResult;
import com.patika.atm.service.transaction.TransactionStrategy;
import com.patika.atm.service.transaction.TransactionStrategyFactory;

/**
 * Facade over the transaction strategies. Owns the transaction boundary, audit logging
 * and the post-commit file event.
 *
 * <p>Business exceptions are deliberately excluded from rollback: strategies validate
 * before mutating balances, so the only database write in a failed operation is the
 * failure audit record, which must survive to be visible to the administrator.</p>
 */
@Service
public class BankingService {

    private static final Logger log = LoggerFactory.getLogger(BankingService.class);

    private final TransactionStrategyFactory strategyFactory;
    private final CustomerRepository customerRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    public BankingService(TransactionStrategyFactory strategyFactory,
                          CustomerRepository customerRepository,
                          AuditService auditService,
                          ApplicationEventPublisher eventPublisher) {
        this.strategyFactory = strategyFactory;
        this.customerRepository = customerRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TransactionResult deposit(TransactionCommand command) {
        return execute(TransactionType.DEPOSIT, command);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TransactionResult withdraw(TransactionCommand command) {
        return execute(TransactionType.WITHDRAW, command);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TransactionResult transfer(TransactionCommand command) {
        return execute(TransactionType.TRANSFER, command);
    }

    private TransactionResult execute(TransactionType type, TransactionCommand command) {
        try {
            TransactionStrategy strategy = strategyFactory.get(type);
            TransactionResult result = strategy.execute(command);

            Customer source = customerRepository.getReferenceById(result.sourceCustomerId());
            Customer target = result.hasTarget()
                    ? customerRepository.getReferenceById(result.targetCustomerId())
                    : null;
            auditService.recordTransactionSuccess(type, source, target, result, command.ipAddress());

            eventPublisher.publishEvent(new TransactionCompletedEvent(
                    LocalDateTime.now(),
                    result.referenceNo(),
                    type,
                    result.amount(),
                    result.sourceUsername(),
                    result.targetUsername(),
                    result.sourceBalanceAfter(),
                    result.targetBalanceAfter(),
                    result.description()));

            log.info("Transaction completed: type={}, reference={}, customer={}, amount={}",
                    type, result.referenceNo(), result.sourceUsername(), result.amount());
            return result;
        } catch (BusinessException ex) {
            Customer source = command.customerId() == null
                    ? null
                    : customerRepository.findById(command.customerId()).orElse(null);
            auditService.recordTransactionFailure(type, source, command.amount(), ex.getMessage(), command.ipAddress());
            log.warn("Transaction failed: type={}, customerId={}, reason={}",
                    type, command.customerId(), ex.getMessage());
            throw ex;
        }
    }
}
