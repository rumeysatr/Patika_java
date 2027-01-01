package com.patika.atm.web.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.dto.AdminDashboard;
import com.patika.atm.dto.AuditView;
import com.patika.atm.dto.CustomerDetail;
import com.patika.atm.dto.CustomerSummary;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.dto.PageResponse;
import com.patika.atm.dto.TransactionView;
import com.patika.atm.security.AccountUserDetails;
import com.patika.atm.service.AuditService;
import com.patika.atm.service.CustomerService;
import com.patika.atm.service.DashboardService;
import com.patika.atm.service.TransactionQueryService;
import com.patika.atm.util.PagingUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin API", description = "Read-only reporting endpoints for the bank administrator")
public class AdminApiController {

    private final DashboardService dashboardService;
    private final CustomerService customerService;
    private final TransactionQueryService transactionQueryService;
    private final AuditService auditService;

    public AdminApiController(DashboardService dashboardService,
                              CustomerService customerService,
                              TransactionQueryService transactionQueryService,
                              AuditService auditService) {
        this.dashboardService = dashboardService;
        this.customerService = customerService;
        this.transactionQueryService = transactionQueryService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Bank-wide dashboard metrics",
            description = "Customer count, total balance, today's logins and 7-day transaction volume.")
    public AdminDashboard dashboard(@AuthenticationPrincipal AccountUserDetails principal) {
        return dashboardService.adminDashboard(principal.getId());
    }

    @GetMapping("/customers")
    @Operation(summary = "List or search customers",
            description = "Paged customer list with an optional search over name, username and e-mail.")
    public PageResponse<CustomerSummary> customers(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size: 5, 10, 20 or 50") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Optional search text") @RequestParam(required = false) String query) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.by(Sort.Direction.ASC, "id"));
        return PageResponse.from(customerService.findCustomerViews(principal.getId(), query, pageable));
    }

    @GetMapping("/customers/{id}")
    @Operation(summary = "Customer detail", description = "Profile, balance and transaction count. Password is always masked.")
    public CustomerDetail customer(@PathVariable Long id) {
        return customerService.getCustomerDetail(id);
    }

    @GetMapping("/customers/{id}/transactions")
    @Operation(summary = "Customer transaction history", description = "Paged transaction history for one customer.")
    public PageResponse<TransactionView> customerTransactions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(transactionQueryService.findForCustomer(id, null, pageable));
    }

    @GetMapping("/logins/today")
    @Operation(summary = "Today's customer logins", description = "Customers who authenticated since midnight.")
    public PageResponse<LoginEventView> todayLogins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findTodayCustomerLogins(pageable));
    }

    @GetMapping("/audits")
    @Operation(summary = "Audit trail", description = "Paged audit events, optionally filtered by event type.")
    public PageResponse<AuditView> audits(
            @Parameter(description = "Optional audit event type filter") @RequestParam(required = false) AuditEventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findAudits(type, pageable));
    }
}
