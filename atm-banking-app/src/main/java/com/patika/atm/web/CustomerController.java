package com.patika.atm.web;

import java.math.BigDecimal;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.patika.atm.domain.enums.TransactionType;
import com.patika.atm.dto.AmountRequest;
import com.patika.atm.dto.TransferRequest;
import com.patika.atm.exception.BusinessException;
import com.patika.atm.security.AccountUserDetails;
import com.patika.atm.service.BankingService;
import com.patika.atm.service.CustomerService;
import com.patika.atm.service.DashboardService;
import com.patika.atm.service.TransactionQueryService;
import com.patika.atm.service.command.TransactionCommand;
import com.patika.atm.service.result.TransactionResult;
import com.patika.atm.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/customer")
public class CustomerController {

    private final DashboardService dashboardService;
    private final BankingService bankingService;
    private final TransactionQueryService transactionQueryService;
    private final CustomerService customerService;

    public CustomerController(DashboardService dashboardService,
                              BankingService bankingService,
                              TransactionQueryService transactionQueryService,
                              CustomerService customerService) {
        this.dashboardService = dashboardService;
        this.bankingService = bankingService;
        this.transactionQueryService = transactionQueryService;
        this.customerService = customerService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.customerDashboard(principal.getId()));
        model.addAttribute("pageTitle", "Hesap Özeti");
        return "customer/dashboard";
    }

    @GetMapping("/deposit")
    public String depositForm(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareAmountForm(principal, model, new AmountRequest());
        model.addAttribute("pageTitle", "Para Yatırma");
        return "customer/deposit";
    }

    @PostMapping("/deposit")
    public String deposit(@AuthenticationPrincipal AccountUserDetails principal,
                          @Valid @ModelAttribute("form") AmountRequest form,
                          BindingResult bindingResult,
                          RedirectAttributes redirectAttributes,
                          HttpServletRequest request,
                          Model model) {
        if (bindingResult.hasErrors()) {
            prepareAmountForm(principal, model, form);
            model.addAttribute("pageTitle", "Para Yatırma");
            return "customer/deposit";
        }
        try {
            TransactionResult result = bankingService.deposit(TransactionCommand.deposit(
                    principal.getId(), form.getAmount(), form.getDescription(), request.getRemoteAddr()));
            redirectAttributes.addFlashAttribute("success",
                    result.message() + " İşlem no: " + result.referenceNo());
            return "redirect:/customer/dashboard";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/deposit";
        }
    }

    @GetMapping("/withdraw")
    public String withdrawForm(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareAmountForm(principal, model, new AmountRequest());
        model.addAttribute("pageTitle", "Para Çekme");
        return "customer/withdraw";
    }

    @PostMapping("/withdraw")
    public String withdraw(@AuthenticationPrincipal AccountUserDetails principal,
                           @Valid @ModelAttribute("form") AmountRequest form,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes,
                           HttpServletRequest request,
                           Model model) {
        if (bindingResult.hasErrors()) {
            prepareAmountForm(principal, model, form);
            model.addAttribute("pageTitle", "Para Çekme");
            return "customer/withdraw";
        }
        try {
            TransactionResult result = bankingService.withdraw(TransactionCommand.withdraw(
                    principal.getId(), form.getAmount(), form.getDescription(), request.getRemoteAddr()));
            redirectAttributes.addFlashAttribute("success",
                    result.message() + " İşlem no: " + result.referenceNo());
            return "redirect:/customer/dashboard";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/withdraw";
        }
    }

    @GetMapping("/transfer")
    public String transferForm(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareTransferForm(principal, model, new TransferRequest());
        model.addAttribute("pageTitle", "Havale");
        return "customer/transfer";
    }

    @PostMapping("/transfer")
    public String transfer(@AuthenticationPrincipal AccountUserDetails principal,
                           @Valid @ModelAttribute("form") TransferRequest form,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes,
                           HttpServletRequest request,
                           Model model) {
        if (bindingResult.hasErrors()) {
            prepareTransferForm(principal, model, form);
            model.addAttribute("pageTitle", "Havale");
            return "customer/transfer";
        }
        try {
            TransactionResult result = bankingService.transfer(TransactionCommand.transfer(
                    principal.getId(), form.getTargetUsername(), form.getAmount(),
                    form.getDescription(), request.getRemoteAddr()));
            redirectAttributes.addFlashAttribute("success",
                    result.message() + " İşlem no: " + result.referenceNo());
            return "redirect:/customer/dashboard";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/customer/transfer";
        }
    }

    @GetMapping("/transactions")
    public String transactions(@AuthenticationPrincipal AccountUserDetails principal,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(required = false) TransactionType type,
                               Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("transactions", transactionQueryService.findForCustomer(principal.getId(), type, pageable));
        model.addAttribute("selectedType", type);
        model.addAttribute("types", TransactionType.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "İşlem Geçmişi");
        return "customer/transactions";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("customer", customerService.getCustomerDetail(principal.getId()));
        model.addAttribute("pageTitle", "Hesap Bilgileri");
        return "customer/profile";
    }

    private void prepareAmountForm(AccountUserDetails principal, Model model, AmountRequest form) {
        model.addAttribute("form", form);
        model.addAttribute("balance", balanceOf(principal));
    }

    private void prepareTransferForm(AccountUserDetails principal, Model model, TransferRequest form) {
        model.addAttribute("form", form);
        model.addAttribute("balance", balanceOf(principal));
    }

    private BigDecimal balanceOf(AccountUserDetails principal) {
        return customerService.getCustomerDetail(principal.getId()).balance();
    }
}
