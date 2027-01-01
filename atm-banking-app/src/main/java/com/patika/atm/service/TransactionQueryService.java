package com.patika.atm.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.TransactionView;
import com.patika.atm.repository.AccountTransactionRepository;

/**
 * Read side of transaction history: customer statements, admin reports and CSV exports.
 */
@Service
public class TransactionQueryService {

    private final AccountTransactionRepository transactionRepository;
    private final ViewMapper viewMapper;

    public TransactionQueryService(AccountTransactionRepository transactionRepository, ViewMapper viewMapper) {
        this.transactionRepository = transactionRepository;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public Page<TransactionView> findForCustomer(Long customerId, TransactionType type, Pageable pageable) {
        Page<AccountTransaction> page = (type == null)
                ? transactionRepository.findForCustomer(customerId, pageable)
                : transactionRepository.findForCustomerAndType(customerId, type, pageable);
        return page.map(transaction -> viewMapper.toTransactionView(transaction, customerId));
    }

    @Transactional(readOnly = true)
    public Page<TransactionView> findAll(Pageable pageable) {
        return transactionRepository.findAllNewest(pageable)
                .map(transaction -> viewMapper.toTransactionView(transaction, null));
    }

    @Transactional(readOnly = true)
    public List<TransactionFileRecord> exportRecords() {
        return transactionRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(viewMapper::toTransactionFileRecord)
                .toList();
    }
}
