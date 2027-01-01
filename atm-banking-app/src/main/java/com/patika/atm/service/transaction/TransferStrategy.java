package com.patika.atm.service.transaction;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.exception.ErrorCode;
import com.patika.atm.exception.InsufficientFundsException;
import com.patika.atm.exception.ResourceNotFoundException;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.CustomerRepository;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.TransactionResult;
import com.patika.atm.util.MoneyFormatter;

@Component
public class TransferStrategy extends AbstractTransactionStrategy {

    public TransferStrategy(CustomerRepository customerRepository,
                            AccountTransactionRepository transactionRepository,
                            ReferenceGenerator referenceGenerator) {
        super(TransactionType.TRANSFER, customerRepository, transactionRepository, referenceGenerator);
    }

    @Override
    protected void validate(TransactionCommand command) {
        super.validate(command);
        if (command.targetUsername() == null || command.targetUsername().isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER, "Alıcı kullanıcı adı zorunludur.");
        }
    }

    @Override
    protected TransactionResult apply(TransactionCommand command) {
        String targetUsername = command.targetUsername().trim();

        // Resolve ids with scalar queries first, so no entity state is read before the locks.
        String sourceUsername = customerRepository.findUsernameById(command.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı: " + command.customerId()));
        if (sourceUsername.equalsIgnoreCase(targetUsername)) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER, "Kendi hesabınıza havale yapamazsınız.");
        }
        Long targetId = customerRepository.findIdByUsername(targetUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Alıcı müşteri bulunamadı: " + targetUsername));

        // Lock both rows in ascending id order to prevent deadlocks between concurrent transfers.
        Customer source;
        Customer target;
        if (command.customerId() < targetId) {
            source = lockCustomer(command.customerId());
            target = lockCustomer(targetId);
        } else {
            target = lockCustomer(targetId);
            source = lockCustomer(command.customerId());
        }

        ensureActive(source);
        if (target.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER, "Alıcı hesap aktif değil.");
        }
        if (source.getBalance().compareTo(command.amount()) < 0) {
            throw new InsufficientFundsException(source.getBalance(), command.amount());
        }

        BigDecimal sourceAfter = source.getBalance().subtract(command.amount());
        BigDecimal targetAfter = target.getBalance().add(command.amount());
        source.setBalance(sourceAfter);
        target.setBalance(targetAfter);
        customerRepository.save(source);
        customerRepository.save(target);

        String referenceNo = referenceGenerator.next();
        String description = normalizedDescription(command);
        saveTransaction(source, target, command.amount(), sourceAfter, targetAfter,
                description, command.ipAddress(), referenceNo);

        String message = MoneyFormatter.formatAmount(command.amount()) + " tutarında havale "
                + target.getFullName() + " hesabına gönderildi. Yeni bakiye: "
                + MoneyFormatter.formatAmount(sourceAfter) + ".";
        return new TransactionResult(TransactionType.TRANSFER, referenceNo, command.amount(),
                sourceAfter, targetAfter,
                source.getId(), source.getUsername(), source.getFullName(),
                target.getId(), target.getUsername(), target.getFullName(), description, message);
    }
}
