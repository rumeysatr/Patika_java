package com.patika.atm.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.Admin;
import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.AuditView;
import com.patika.atm.dto.CustomerDetail;
import com.patika.atm.dto.CustomerSummary;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.dto.TransactionView;

/**
 * Maps entities to read models. Must be called inside an active transaction when lazy
 * associations (customer.admin, transaction.source/target) are accessed.
 */
@Component
public class ViewMapper {

    public static final String MASKED_PASSWORD = "••••••••";

    public CustomerSummary toCustomerSummary(Customer customer) {
        return new CustomerSummary(
                customer.getId(),
                customer.getFullName(),
                customer.getUsername(),
                customer.getEmail(),
                customer.getBalance(),
                customer.getStatus(),
                customer.getStatus().getLabel(),
                customer.getFailedLoginAttempts(),
                customer.getLastLoginAt(),
                customer.getCreatedAt());
    }

    public CustomerDetail toCustomerDetail(Customer customer, long transactionCount) {
        Admin admin = customer.getAdmin();
        return new CustomerDetail(
                customer.getId(),
                customer.getFullName(),
                customer.getUsername(),
                customer.getEmail(),
                customer.getBalance(),
                customer.getStatus(),
                customer.getStatus().getLabel(),
                customer.getFailedLoginAttempts(),
                customer.getLastLoginAt(),
                customer.getLastLoginIp(),
                customer.getCreatedAt(),
                MASKED_PASSWORD,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getFullName() : null,
                transactionCount);
    }

    public TransactionView toTransactionView(AccountTransaction transaction, Long viewerCustomerId) {
        Customer source = transaction.getSourceCustomer();
        Customer target = transaction.getTargetCustomer();
        String sourceName = source != null ? source.getFullName() : "-";
        String targetName = target != null ? target.getFullName() : "-";

        String direction = null;
        BigDecimal signedAmount = null;
        BigDecimal balanceAfter = null;
        String counterparty;

        switch (transaction.getType()) {
            case DEPOSIT -> {
                direction = "IN";
                signedAmount = transaction.getAmount();
                balanceAfter = transaction.getSourceBalanceAfter();
                counterparty = "Nakit yatırma";
            }
            case WITHDRAW -> {
                direction = "OUT";
                signedAmount = transaction.getAmount().negate();
                balanceAfter = transaction.getSourceBalanceAfter();
                counterparty = "Nakit çekme";
            }
            case TRANSFER -> {
                if (viewerCustomerId == null) {
                    counterparty = sourceName + " → " + targetName;
                } else if (target != null && viewerCustomerId.equals(target.getId())) {
                    direction = "IN";
                    signedAmount = transaction.getAmount();
                    balanceAfter = transaction.getTargetBalanceAfter() != null
                            ? transaction.getTargetBalanceAfter()
                            : transaction.getSourceBalanceAfter();
                    counterparty = sourceName;
                } else {
                    direction = "OUT";
                    signedAmount = transaction.getAmount().negate();
                    balanceAfter = transaction.getSourceBalanceAfter();
                    counterparty = targetName;
                }
            }
            default -> counterparty = "";
        }

        return new TransactionView(
                transaction.getId(),
                transaction.getReferenceNo(),
                transaction.getType(),
                transaction.getType().getLabel(),
                direction,
                transaction.getAmount(),
                signedAmount,
                balanceAfter,
                counterparty,
                transaction.getDescription(),
                transaction.getStatus(),
                transaction.getStatus().getLabel(),
                transaction.getCreatedAt(),
                source != null ? source.getId() : null,
                sourceName,
                target != null ? target.getId() : null,
                targetName);
    }

    public LoginEventView toLoginEventView(AuditEvent event) {
        Customer customer = event.getCustomer();
        return new LoginEventView(
                event.getId(),
                customer != null ? customer.getId() : null,
                event.getActorUsername(),
                customer != null ? customer.getFullName() : null,
                customer != null ? customer.getEmail() : null,
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public AuditView toAuditView(AuditEvent event) {
        Customer customer = event.getCustomer();
        return new AuditView(
                event.getId(),
                event.getType(),
                event.getType().getLabel(),
                event.getActorUsername(),
                customer != null ? customer.getId() : null,
                customer != null ? customer.getFullName() : null,
                event.getAmount(),
                event.getReferenceNo(),
                event.getMessage(),
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public CustomerFileRecord toCustomerFileRecord(Customer customer) {
        return new CustomerFileRecord(
                customer.getCreatedAt(),
                customer.getId(),
                customer.getUsername(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getStatus().name(),
                customer.getBalance());
    }

    public TransactionFileRecord toTransactionFileRecord(AccountTransaction transaction) {
        return new TransactionFileRecord(
                transaction.getCreatedAt(),
                transaction.getReferenceNo(),
                transaction.getType().name(),
                transaction.getStatus().name(),
                transaction.getAmount(),
                transaction.getSourceCustomer() != null ? transaction.getSourceCustomer().getUsername() : "",
                transaction.getTargetCustomer() != null ? transaction.getTargetCustomer().getUsername() : "",
                transaction.getSourceBalanceAfter(),
                transaction.getTargetBalanceAfter(),
                transaction.getDescription());
    }
}
