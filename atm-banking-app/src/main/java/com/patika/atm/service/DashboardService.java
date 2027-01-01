package com.patika.atm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.AdminDashboard;
import com.patika.atm.dto.CustomerDashboard;
import com.patika.atm.dto.CustomerSummary;
import com.patika.atm.dto.DailyVolume;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.dto.TransactionView;
import com.patika.atm.exception.ResourceNotFoundException;
import com.patika.atm.repository.AccountTransactionRepository;
import com.patika.atm.repository.CustomerRepository;

/**
 * Builds dashboard read models. Aggregations use the Stream API so the reporting logic
 * stays declarative and easy to test.
 */
@Service
public class DashboardService {

    private static final int RECENT_TRANSACTION_LIMIT = 6;
    private static final int WEEK_DAYS = 7;

    private final CustomerRepository customerRepository;
    private final AccountTransactionRepository transactionRepository;
    private final AuditService auditService;
    private final ViewMapper viewMapper;

    public DashboardService(CustomerRepository customerRepository,
                            AccountTransactionRepository transactionRepository,
                            AuditService auditService,
                            ViewMapper viewMapper) {
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.viewMapper = viewMapper;
    }

    @Transactional(readOnly = true)
    public CustomerDashboard customerDashboard(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı: " + customerId));

        BigDecimal totalDeposited = transactionRepository.sumSent(
                customerId, TransactionType.DEPOSIT, TransactionStatus.SUCCESS);
        BigDecimal totalWithdrawn = transactionRepository.sumSent(
                customerId, TransactionType.WITHDRAW, TransactionStatus.SUCCESS);
        BigDecimal totalSent = transactionRepository.sumSent(
                customerId, TransactionType.TRANSFER, TransactionStatus.SUCCESS);
        BigDecimal totalReceived = transactionRepository.sumReceived(
                customerId, TransactionType.TRANSFER, TransactionStatus.SUCCESS);
        long transactionCount = transactionRepository.countForCustomer(customerId, TransactionStatus.SUCCESS);

        List<TransactionView> recent = transactionRepository
                .findRecentForCustomer(customerId, PageRequest.of(0, RECENT_TRANSACTION_LIMIT))
                .stream()
                .map(transaction -> viewMapper.toTransactionView(transaction, customerId))
                .toList();

        return new CustomerDashboard(
                customer.getId(),
                customer.getFullName(),
                customer.getUsername(),
                customer.getBalance(),
                totalDeposited,
                totalWithdrawn,
                totalSent,
                totalReceived,
                transactionCount,
                recent,
                customer.getLastLoginAt(),
                customer.getLastLoginIp());
    }

    @Transactional(readOnly = true)
    public AdminDashboard adminDashboard(Long adminId) {
        long customerCount = customerRepository.countByAdminId(adminId);
        BigDecimal totalBalance = customerRepository.sumBalanceByAdminId(adminId);

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        long todayLoginCount = auditService.countTodayCustomerLogins();

        List<AccountTransaction> todayTransactions = transactionRepository.findAllInRange(startOfDay, endOfDay);
        List<AccountTransaction> successfulToday = todayTransactions.stream()
                .filter(transaction -> transaction.getStatus() == TransactionStatus.SUCCESS)
                .toList();
        BigDecimal todayVolume = successfulToday.stream()
                .map(AccountTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long todayTransactionCount = successfulToday.stream().count();

        LocalDate firstDay = today.minusDays(WEEK_DAYS - 1L);
        List<AccountTransaction> weekTransactions = transactionRepository.findAllInRange(
                firstDay.atStartOfDay(), endOfDay);
        Map<LocalDate, List<AccountTransaction>> byDay = weekTransactions.stream()
                .filter(transaction -> transaction.getStatus() == TransactionStatus.SUCCESS)
                .collect(Collectors.groupingBy(transaction -> transaction.getCreatedAt().toLocalDate()));

        List<DailyVolume> rawSeries = IntStream.rangeClosed(0, WEEK_DAYS - 1)
                .mapToObj(offset -> firstDay.plusDays(offset))
                .map(day -> {
                    List<AccountTransaction> dayTransactions = byDay.getOrDefault(day, List.of());
                    BigDecimal dayAmount = dayTransactions.stream()
                            .map(AccountTransaction::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new DailyVolume(day, dayAmount, dayTransactions.size(), 0);
                })
                .toList();

        BigDecimal maxDayAmount = rawSeries.stream()
                .map(DailyVolume::amount)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        List<DailyVolume> weeklySeries = rawSeries.stream()
                .map(day -> new DailyVolume(day.date(), day.amount(), day.transactionCount(), barPercent(day, maxDayAmount)))
                .toList();

        List<CustomerSummary> topCustomers = customerRepository
                .findTopByBalance(adminId, PageRequest.of(0, 5))
                .stream()
                .map(viewMapper::toCustomerSummary)
                .toList();

        List<TransactionView> recentTransactions = transactionRepository.findTop8ByOrderByCreatedAtDesc()
                .stream()
                .map(transaction -> viewMapper.toTransactionView(transaction, null))
                .toList();

        List<LoginEventView> todayLogins = auditService.findTodayCustomerLogins(RECENT_TRANSACTION_LIMIT);

        return new AdminDashboard(
                customerCount,
                totalBalance,
                todayLoginCount,
                todayVolume,
                todayTransactionCount,
                weeklySeries,
                topCustomers,
                recentTransactions,
                todayLogins);
    }

    private int barPercent(DailyVolume day, BigDecimal maxAmount) {
        if (day.transactionCount() == 0 || maxAmount.signum() == 0) {
            return 0;
        }
        int percent = day.amount()
                .multiply(BigDecimal.valueOf(100))
                .divide(maxAmount, 0, RoundingMode.HALF_UP)
                .intValue();
        return Math.max(percent, 6);
    }
}
