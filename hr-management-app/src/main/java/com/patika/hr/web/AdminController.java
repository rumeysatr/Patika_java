package com.patika.hr.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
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

import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.AuditEventType;
import com.patika.hr.domain.enums.Department;
import com.patika.hr.domain.enums.EmploymentType;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.dto.EmployeeDetail;
import com.patika.hr.dto.EmployeeUpdateRequest;
import com.patika.hr.dto.LeaveRequestForm;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.security.AccountUserDetails;
import com.patika.hr.service.AuditService;
import com.patika.hr.service.DashboardService;
import com.patika.hr.service.EmployeeFileRecord;
import com.patika.hr.service.EmployeeService;
import com.patika.hr.service.LeaveFileRecord;
import com.patika.hr.service.LeaveService;
import com.patika.hr.service.PayrollService;
import com.patika.hr.service.command.EmployeeUpdateCommand;
import com.patika.hr.service.export.EmployeeCsvExporter;
import com.patika.hr.service.export.LeaveCsvExporter;
import com.patika.hr.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final EmployeeService employeeService;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final AuditService auditService;
    private final EmployeeCsvExporter employeeCsvExporter;
    private final LeaveCsvExporter leaveCsvExporter;

    public AdminController(DashboardService dashboardService,
                           EmployeeService employeeService,
                           LeaveService leaveService,
                           PayrollService payrollService,
                           AuditService auditService,
                           EmployeeCsvExporter employeeCsvExporter,
                           LeaveCsvExporter leaveCsvExporter) {
        this.dashboardService = dashboardService;
        this.employeeService = employeeService;
        this.leaveService = leaveService;
        this.payrollService = payrollService;
        this.auditService = auditService;
        this.employeeCsvExporter = employeeCsvExporter;
        this.leaveCsvExporter = leaveCsvExporter;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.adminDashboard(principal.getId()));
        model.addAttribute("pageTitle", "İK Paneli");
        return "admin/dashboard";
    }

    @GetMapping("/employees")
    public String employees(@AuthenticationPrincipal AccountUserDetails principal,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(required = false) String query,
                            @RequestParam(required = false) Department department,
                            @RequestParam(required = false) AccountStatus status,
                            Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.ASC, "id"));
        model.addAttribute("employees", employeeService.findEmployeeViews(
                principal.getId(), query, department, status, pageable));
        model.addAttribute("query", query);
        model.addAttribute("selectedDepartment", department);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("departments", Department.values());
        model.addAttribute("statuses", AccountStatus.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "Çalışanlar");
        return "admin/employees";
    }

    @GetMapping("/employees/{id}")
    public String employeeDetail(@AuthenticationPrincipal AccountUserDetails principal,
                                 @PathVariable Long id,
                                 @RequestParam(defaultValue = "0") int page,
                                 Model model) {
        model.addAttribute("employee", employeeService.getEmployeeDetail(id));
        model.addAttribute("leaves", leaveService.findLeavesForEmployee(
                id, null, PagingUtils.pageable(page, 8, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("loginHistory", auditService.findLoginHistory(id, 8));
        model.addAttribute("loginCount", auditService.countLoginHistory(id));
        model.addAttribute("leavesBasePath", "/admin/employees/" + id);
        model.addAttribute("pageTitle", "Çalışan Detayı");
        return "admin/employee-detail";
    }

    @GetMapping("/employees/{id}/edit")
    public String editEmployeeForm(@PathVariable Long id, Model model) {
        EmployeeDetail detail = employeeService.getEmployeeDetail(id);
        model.addAttribute("employee", detail);
        model.addAttribute("form", toUpdateRequest(detail));
        prepareEmployeeEditModel(model);
        model.addAttribute("pageTitle", "Çalışan Düzenle");
        return "admin/employee-edit";
    }

    @PostMapping("/employees/{id}/edit")
    public String updateEmployee(@PathVariable Long id,
                                 @Valid @ModelAttribute("form") EmployeeUpdateRequest form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal AccountUserDetails principal,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("employee", employeeService.getEmployeeDetail(id));
            prepareEmployeeEditModel(model);
            model.addAttribute("pageTitle", "Çalışan Düzenle");
            return "admin/employee-edit";
        }
        try {
            employeeService.updateEmployee(new EmployeeUpdateCommand(
                    id, form.getFullName(), form.getEmail(), form.getDepartment(),
                    form.getPosition(), form.getEmploymentType(), form.getSalary(), form.getHireDate()),
                    principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Çalışan bilgileri güncellendi.");
            return "redirect:/admin/employees/" + id;
        } catch (BusinessException ex) {
            model.addAttribute("employee", employeeService.getEmployeeDetail(id));
            prepareEmployeeEditModel(model);
            model.addAttribute("formError", ex.getMessage());
            model.addAttribute("pageTitle", "Çalışan Düzenle");
            return "admin/employee-edit";
        }
    }

    @PostMapping("/employees/{id}/unlock")
    public String unlockEmployee(@PathVariable Long id,
                                 @AuthenticationPrincipal AccountUserDetails principal,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes) {
        try {
            employeeService.unlockEmployee(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Hesabın blokesi kaldırıldı. Çalışan tekrar giriş yapabilir.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/employees/" + id;
    }

    @GetMapping("/leaves")
    public String leaves(@AuthenticationPrincipal AccountUserDetails principal,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size,
                         @RequestParam(required = false) LeaveStatus status,
                         @RequestParam(required = false) LeaveType type,
                         Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("leaves", leaveService.findLeavesForAdmin(principal.getId(), status, type, pageable));
        model.addAttribute("statuses", LeaveStatus.values());
        model.addAttribute("types", LeaveType.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedType", type);
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "İzin Talepleri");
        return "admin/leaves";
    }

    @PostMapping("/leaves/{id}/approve")
    public String approveLeave(@PathVariable Long id,
                               @AuthenticationPrincipal AccountUserDetails principal,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        try {
            leaveService.approveLeave(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İzin talebi onaylandı.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/leaves";
    }

    @PostMapping("/leaves/{id}/reject")
    public String rejectLeave(@PathVariable Long id,
                              @AuthenticationPrincipal AccountUserDetails principal,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        try {
            leaveService.rejectLeave(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İzin talebi reddedildi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/leaves";
    }

    @GetMapping("/leaves/today")
    public String todayLeaves(@AuthenticationPrincipal AccountUserDetails principal,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.unsorted());
        model.addAttribute("leaves", leaveService.findTodayLeaves(principal.getId(), LocalDate.now(), pageable));
        model.addAttribute("size", safeSize);
        model.addAttribute("pageTitle", "Bugün İzinde Olanlar");
        return "admin/leaves-today";
    }

    @GetMapping("/payroll")
    public String payroll(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("payroll", payrollService.summary(principal.getId()));
        model.addAttribute("employees", employeeService.findPayrollEmployees(principal.getId()));
        model.addAttribute("pageTitle", "Maaş Raporu");
        return "admin/payroll";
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

    @GetMapping("/export/employees.csv")
    public void exportEmployees(@AuthenticationPrincipal AccountUserDetails principal,
                                HttpServletRequest request,
                                HttpServletResponse response) throws IOException {
        List<EmployeeFileRecord> records = employeeService.exportRecords(principal.getId());
        String fileName = "employees.csv";
        prepareCsvResponse(response, fileName);
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        employeeCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), fileName, records.size(), request.getRemoteAddr());
    }

    @GetMapping("/export/leaves.csv")
    public void exportLeaves(@AuthenticationPrincipal AccountUserDetails principal,
                             HttpServletRequest request,
                             HttpServletResponse response) throws IOException {
        List<LeaveFileRecord> records = leaveService.exportRecords(principal.getId());
        String fileName = "leaves.csv";
        prepareCsvResponse(response, fileName);
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        leaveCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), fileName, records.size(), request.getRemoteAddr());
    }

    private void prepareCsvResponse(HttpServletResponse response, String fileName) {
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
    }

    private void prepareEmployeeEditModel(Model model) {
        model.addAttribute("departments", Department.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
    }

    private EmployeeUpdateRequest toUpdateRequest(EmployeeDetail detail) {
        EmployeeUpdateRequest form = new EmployeeUpdateRequest();
        form.setFullName(detail.fullName());
        form.setEmail(detail.email());
        form.setDepartment(detail.department());
        form.setPosition(detail.position());
        form.setEmploymentType(detail.employmentType());
        form.setSalary(detail.salary());
        form.setHireDate(detail.hireDate());
        return form;
    }
}
