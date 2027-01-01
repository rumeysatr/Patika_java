package com.patika.atm.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.Admin;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;
import com.patika.atm.dto.CustomerDetail;
import com.patika.atm.dto.CustomerSummary;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.exception.ErrorCode;
import com.patika.atm.exception.ResourceNotFoundException;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.CustomerRepository;

/**
 * Admin-facing customer queries and account administration.
 */
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AdminRepository adminRepository;
    private final AccountTransactionRepository transactionRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;

    public CustomerService(CustomerRepository customerRepository,
                           AdminRepository adminRepository,
                           AccountTransactionRepository transactionRepository,
                           AuditService auditService,
                           ViewMapper viewMapper) {
        this.customerRepository = customerRepository;
        this.adminRepository = adminRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public CustomerDetail getCustomerDetail(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı: " + customerId));
        long transactionCount = transactionRepository.countForCustomer(
                customerId, com.patika.atm.domain.enums.TransactionStatus.SUCCESS);
        return viewMapper.toCustomerDetail(customer, transactionCount);
    }

    @Transactional(readOnly = true)
    public Page<CustomerSummary> findCustomerViews(Long adminId, String query, Pageable pageable) {
        Page<Customer> page = (query == null || query.isBlank())
                ? customerRepository.findAllByAdminId(adminId, pageable)
                : customerRepository.searchByAdminId(adminId, query.trim(), pageable);
        return page.map(viewMapper::toCustomerSummary);
    }

    @Transactional(readOnly = true)
    public List<CustomerSummary> findTopCustomers(Long adminId, int limit) {
        return customerRepository.findTopByBalance(adminId, PageRequest.of(0, Math.max(limit, 1)))
                .stream()
                .map(viewMapper::toCustomerSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countCustomers(Long adminId) {
        return customerRepository.countByAdminId(adminId);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalBalance(Long adminId) {
        return customerRepository.sumBalanceByAdminId(adminId);
    }

    @Transactional(readOnly = true)
    public List<CustomerFileRecord> exportRecords(Long adminId) {
        return customerRepository.findAllByAdminIdOrderById(adminId)
                .stream()
                .map(viewMapper::toCustomerFileRecord)
                .toList();
    }

    @Transactional
    public void unlockCustomer(Long customerId, String adminUsername, String ipAddress) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı: " + customerId));
        Admin admin = adminRepository.findByUsernameIgnoreCase(adminUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Yönetici bulunamadı: " + adminUsername));

        if (customer.getStatus() == AccountStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION, "Hesap zaten aktif.");
        }

        customer.setStatus(AccountStatus.ACTIVE);
        customer.setFailedLoginAttempts(0);
        customerRepository.save(customer);
        auditService.recordAccountUnlocked(customer, admin, ipAddress);
    }
}
