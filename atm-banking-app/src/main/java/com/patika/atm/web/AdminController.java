package com.patika.atm.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.patika.atm.domain.enums.AuditEventType;
import com.patika.atm.dto.LoginEventView;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.security.AccountUserDetails;
import com.patika.atm.service.AuditService;
import com.patika.atm.service.CustomerFileRecord;
import com.patika.atm.service.CustomerService;
import com.patika.atm.service.DashboardService;
import com.patika.atm.service.FileStorageService;
import com.patika.atm.service.TransactionFileRecord;
import com.patika.atm.service.TransactionQueryService;
import com.patika.atm.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final CustomerService customerService;
    private final TransactionQueryService transactionQueryService;
    private final AuditService auditService;
    private final FileStorageService fileStorageService;

    public AdminController(DashboardService dashboardService,
                           CustomerService customerService,
                           TransactionQueryService transactionQueryService,
                           AuditService auditService,
                           FileStorageService fileStorageService) {
        this.dashboardService = dashboardService;
        this.customerService = customerService;
        this.transactionQueryService = transactionQueryService;
        this.auditService = auditService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.adminDashboard(principal.getId()));
        model.addAttribute("pageTitle", "Yönetim Paneli");
        return "admin/dashboard";
    }

    @GetMapping("/customers")
    public String customers(@AuthenticationPrincipal AccountUserDetails principal,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(required = false) String query,
                            Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.ASC, "id"));
        model.addAttribute("customers", customerService.findCustomerViews(principal.getId(), query, pageable));
        model.addAttribute("query", query);
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "Müşteriler");
        return "admin/customers";
    }

    @GetMapping("/customers/{id}")
    public String customerDetail(@PathVariable Long id,
                                 @RequestParam(defaultValue = "0") int page,
                                 Model model) {
        model.addAttribute("customer", customerService.getCustomerDetail(id));
        model.addAttribute("transactions", transactionQueryService.findForCustomer(
                id, null, PagingUtils.pageable(page, 8, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("loginHistory", auditService.findLoginHistory(id, 8));
        model.addAttribute("loginCount", auditService.countLoginHistory(id));
        model.addAttribute("transactionsBasePath", "/admin/customers/" + id);
        model.addAttribute("pageTitle", "Müşteri Detayı");
        return "admin/customer-detail";
    }

    @PostMapping("/customers/{id}/unlock")
    public String unlock(@PathVariable Long id,
                         @AuthenticationPrincipal AccountUserDetails principal,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        try {
            customerService.unlockCustomer(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Hesabın blokesi kaldırıldı. Müşteri tekrar giriş yapabilir.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/customers/" + id;
    }

    @GetMapping("/logins")
    public String todayLogins(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.unsorted());
        model.addAttribute("logins", auditService.findTodayCustomerLogins(pageable));
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "Bugün Giriş Yapanlar");
        return "admin/logins";
    }

    @GetMapping("/audits")
    public String audits(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         @RequestParam(required = false) AuditEventType type,
                         Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.unsorted());
        model.addAttribute("audits", auditService.findAudits(type, pageable));
        model.addAttribute("types", AuditEventType.values());
        model.addAttribute("selectedType", type);
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "Denetim Kayıtları");
        return "admin/audits";
    }

    @GetMapping("/export/customers.csv")
    public void exportCustomers(@AuthenticationPrincipal AccountUserDetails principal,
                                HttpServletRequest request,
                                HttpServletResponse response) throws IOException {
        List<CustomerFileRecord> records = customerService.exportRecords(principal.getId());
        String fileName = "customers.csv";
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        fileStorageService.writeCustomersCsv(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), fileName, records.size(), request.getRemoteAddr());
    }

    @GetMapping("/export/transactions.csv")
    public void exportTransactions(@AuthenticationPrincipal AccountUserDetails principal,
                                   HttpServletRequest request,
                                   HttpServletResponse response) throws IOException {
        List<TransactionFileRecord> records = transactionQueryService.exportRecords();
        String fileName = "transactions.csv";
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        fileStorageService.writeTransactionsCsv(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), fileName, records.size(), request.getRemoteAddr());
    }
}
