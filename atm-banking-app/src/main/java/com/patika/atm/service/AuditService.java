package com.patika.atm.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.Admin;
import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.AuditView;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.repository.AuditEventRepository;
import com.patika.atm.service.result.TransactionResult;
import com.patika.atm.util.MaskingUtils;

/**
 * Persists the database audit trail and writes one structured line per event to the
 * dedicated {@code AUDIT} logger (logs/audit.log).
 */
@Service
@Transactional
public class AuditService {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final AuditEventRepository auditEventRepository;
    private final ViewMapper viewMapper;

    public AuditService(AuditEventRepository auditEventRepository, ViewMapper viewMapper) {
        this.auditEventRepository = auditEventRepository;
        this.viewMapper = viewMapper;
    }

    public AuditEvent recordRegistration(Customer customer, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.REGISTER)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message("Yeni müşteri kaydı: " + customer.getUsername()
                        + " (" + MaskingUtils.maskEmail(customer.getEmail()) + ")")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginSuccess(Customer customer, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_SUCCESS)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message("Müşteri sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginFailed(Customer customer, int attempt, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_FAILED)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message("Hatalı şifre denemesi (" + attempt + "/" + AuthService.MAX_LOGIN_ATTEMPTS + ").")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordLoginBlocked(Customer customer, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.LOGIN_BLOCKED)
                .actorUsername(customer.getUsername())
                .customer(customer)
                .message(AuthService.MAX_LOGIN_ATTEMPTS + " hatalı giriş denemesi sonrası hesap bloke edildi.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordAdminLogin(Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.ADMIN_LOGIN)
                .actorUsername(admin.getUsername())
                .message("Banka yöneticisi sisteme giriş yaptı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordTransactionSuccess(TransactionType type, Customer source, Customer target,
                                               TransactionResult result, String ipAddress) {
        String message = result.message();
        if (type == TransactionType.TRANSFER && target != null) {
            message = "Havale: " + source.getUsername() + " → " + target.getUsername() + ". " + message;
        }
        return save(AuditEvent.builder()
                .type(successType(type))
                .actorUsername(source.getUsername())
                .customer(source)
                .amount(result.amount())
                .referenceNo(result.referenceNo())
                .message(message)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordTransactionFailure(TransactionType type, Customer source, BigDecimal amount,
                                               String reason, String ipAddress) {
        return save(AuditEvent.builder()
                .type(failureType(type))
                .actorUsername(source != null ? source.getUsername() : "unknown")
                .customer(source)
                .amount(amount)
                .message("İşlem başarısız (" + type.getLabel() + "): " + reason)
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordAccountUnlocked(Customer customer, Admin admin, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.ACCOUNT_UNLOCKED)
                .actorUsername(admin.getUsername())
                .customer(customer)
                .message(admin.getFullName() + " hesabın blokesini kaldırdı.")
                .ipAddress(ipAddress)
                .build());
    }

    public AuditEvent recordExport(String adminUsername, String fileName, int rowCount, String ipAddress) {
        return save(AuditEvent.builder()
                .type(AuditEventType.EXPORT)
                .actorUsername(adminUsername)
                .message("CSV dışa aktarıldı: " + fileName + " (" + rowCount + " kayıt).")
                .ipAddress(ipAddress)
                .build());
    }

    @Transactional(readOnly = true)
    public Page<AuditView> findAudits(AuditEventType type, Pageable pageable) {
        Page<AuditEvent> page = type == null
                ? auditEventRepository.findAllNewest(pageable)
                : auditEventRepository.findByTypeNewest(type, pageable);
        return page.map(viewMapper::toAuditView);
    }

    @Transactional(readOnly = true)
    public Page<LoginEventView> findTodayCustomerLogins(Pageable pageable) {
        return auditEventRepository
                .findCustomerLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView);
    }

    @Transactional(readOnly = true)
    public java.util.List<LoginEventView> findTodayCustomerLogins(int limit) {
        Pageable pageable = PageRequest.of(0, Math.max(limit, 1));
        return auditEventRepository
                .findCustomerLoginsInRange(AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow(), pageable)
                .map(viewMapper::toLoginEventView)
                .getContent();
    }

    @Transactional(readOnly = true)
    public long countTodayCustomerLogins() {
        return auditEventRepository.countCustomerLoginsInRange(
                AuditEventType.LOGIN_SUCCESS, startOfToday(), startOfTomorrow());
    }

    @Transactional(readOnly = true)
    public java.util.List<LoginEventView> findLoginHistory(Long customerId, int limit) {
        return auditEventRepository
                .findLoginHistory(customerId, AuditEventType.LOGIN_SUCCESS, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toLoginEventView)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countLoginHistory(Long customerId) {
        return auditEventRepository.countLoginHistory(customerId, AuditEventType.LOGIN_SUCCESS);
    }

    private AuditEvent save(AuditEvent event) {
        event.setMessage(truncate(MaskingUtils.sanitizeForLog(event.getMessage()), MAX_MESSAGE_LENGTH));
        AuditEvent saved = auditEventRepository.save(event);
        AUDIT.info("type={} actor={} customerId={} amount={} ref={} ip={} message={}",
                saved.getType(),
                saved.getActorUsername(),
                saved.getCustomer() != null ? saved.getCustomer().getId() : "-",
                saved.getAmount() != null ? saved.getAmount().toPlainString() : "-",
                saved.getReferenceNo() != null ? saved.getReferenceNo() : "-",
                saved.getIpAddress() != null ? saved.getIpAddress() : "-",
                saved.getMessage());
        return saved;
    }

    private AuditEventType successType(TransactionType type) {
        return switch (type) {
            case DEPOSIT -> AuditEventType.DEPOSIT_SUCCESS;
            case WITHDRAW -> AuditEventType.WITHDRAW_SUCCESS;
            case TRANSFER -> AuditEventType.TRANSFER_SUCCESS;
        };
    }

    private AuditEventType failureType(TransactionType type) {
        return switch (type) {
            case DEPOSIT -> AuditEventType.DEPOSIT_FAILED;
            case WITHDRAW -> AuditEventType.WITHDRAW_FAILED;
            case TRANSFER -> AuditEventType.TRANSFER_FAILED;
        };
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private LocalDateTime startOfToday() {
        return LocalDate.now().atStartOfDay();
    }

    private LocalDateTime startOfTomorrow() {
        return startOfToday().plusDays(1);
    }
}
