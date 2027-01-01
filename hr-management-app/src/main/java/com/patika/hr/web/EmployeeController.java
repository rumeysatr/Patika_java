package com.patika.hr.web;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.dto.LeaveRequestForm;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.security.AccountUserDetails;
import com.patika.hr.service.DashboardService;
import com.patika.hr.service.EmployeeService;
import com.patika.hr.service.LeaveService;
import com.patika.hr.service.command.LeaveRequestCommand;
import com.patika.hr.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    private final DashboardService dashboardService;
    private final LeaveService leaveService;
    private final EmployeeService employeeService;

    public EmployeeController(DashboardService dashboardService,
                              LeaveService leaveService,
                              EmployeeService employeeService) {
        this.dashboardService = dashboardService;
        this.leaveService = leaveService;
        this.employeeService = employeeService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.employeeDashboard(principal.getId()));
        model.addAttribute("pageTitle", "Çalışan Paneli");
        return "employee/dashboard";
    }

    @GetMapping("/leaves")
    public String leaves(@AuthenticationPrincipal AccountUserDetails principal,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         @RequestParam(required = false) LeaveStatus status,
                         Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("leaves", leaveService.findLeavesForEmployee(principal.getId(), status, pageable));
        model.addAttribute("statuses", LeaveStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "İzin Taleplerim");
        return "employee/leaves";
    }

    @GetMapping("/leaves/new")
    public String leaveForm(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareLeaveForm(model, new LeaveRequestForm());
        model.addAttribute("employeeName", principal.getDisplayName());
        model.addAttribute("pageTitle", "Yeni İzin Talebi");
        return "employee/leave-form";
    }

    @PostMapping("/leaves")
    public String createLeave(@AuthenticationPrincipal AccountUserDetails principal,
                              @Valid @ModelAttribute("form") LeaveRequestForm form,
                              BindingResult bindingResult,
                              HttpServletRequest request,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepareLeaveForm(model, form);
            model.addAttribute("pageTitle", "Yeni İzin Talebi");
            return "employee/leave-form";
        }
        try {
            LeaveRequest leave = leaveService.requestLeave(principal.getId(), new LeaveRequestCommand(
                    form.getType(), form.getStartDate(), form.getEndDate(), form.getReason()),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "İzin talebiniz oluşturuldu. Talep no: " + leave.getReferenceNo()
                            + ". İnsan kaynakları incelemesi bekleniyor.");
            return "redirect:/employee/leaves";
        } catch (BusinessException ex) {
            prepareLeaveForm(model, form);
            model.addAttribute("formError", ex.getMessage());
            model.addAttribute("pageTitle", "Yeni İzin Talebi");
            return "employee/leave-form";
        }
    }

    @PostMapping("/leaves/{id}/cancel")
    public String cancelLeave(@AuthenticationPrincipal AccountUserDetails principal,
                              @PathVariable Long id,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        try {
            leaveService.cancelLeave(id, principal.getId(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İzin talebiniz iptal edildi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/employee/leaves";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("employee", employeeService.getEmployeeDetail(principal.getId()));
        model.addAttribute("pageTitle", "Profilim");
        return "employee/profile";
    }

    private void prepareLeaveForm(Model model, LeaveRequestForm form) {
        model.addAttribute("form", form);
        model.addAttribute("types", LeaveType.values());
    }
}
