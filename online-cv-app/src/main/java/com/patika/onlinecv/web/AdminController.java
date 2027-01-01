package com.patika.onlinecv.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.AuditEventType;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.security.AccountUserDetails;
import com.patika.onlinecv.service.AuditService;
import com.patika.onlinecv.service.CvUserFileRecord;
import com.patika.onlinecv.service.CvUserService;
import com.patika.onlinecv.service.DashboardService;
import com.patika.onlinecv.service.export.CvUserCsvExporter;
import com.patika.onlinecv.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final CvUserService cvUserService;
    private final AuditService auditService;
    private final CvUserCsvExporter cvUserCsvExporter;

    public AdminController(DashboardService dashboardService,
                           CvUserService cvUserService,
                           AuditService auditService,
                           CvUserCsvExporter cvUserCsvExporter) {
        this.dashboardService = dashboardService;
        this.cvUserService = cvUserService;
        this.auditService = auditService;
        this.cvUserCsvExporter = cvUserCsvExporter;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.adminDashboard(principal.getId()));
        model.addAttribute("pageTitle", "İK Paneli");
        return "admin/dashboard";
    }

    @GetMapping("/candidates")
    public String candidates(@AuthenticationPrincipal AccountUserDetails principal,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size,
                             @RequestParam(required = false) String query,
                             @RequestParam(required = false) JobField field,
                             @RequestParam(required = false) City city,
                             @RequestParam(required = false) EducationLevel education,
                             @RequestParam(required = false) MilitaryStatus military,
                             @RequestParam(required = false) Integer minExperience,
                             @RequestParam(required = false) RetentionStatus retentionStatus,
                             @RequestParam(required = false) AccountStatus status,
                             Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.ASC, "id"));
        model.addAttribute("candidates", cvUserService.findCandidateViews(
                principal.getId(), query, field, city, education, military, minExperience,
                retentionStatus, status, pageable));
        model.addAttribute("query", query);
        model.addAttribute("selectedField", field);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedEducation", education);
        model.addAttribute("selectedMilitary", military);
        model.addAttribute("minExperience", minExperience);
        model.addAttribute("selectedRetentionStatus", retentionStatus);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("fields", JobField.values());
        model.addAttribute("cities", City.values());
        model.addAttribute("educationLevels", EducationLevel.values());
        model.addAttribute("militaryStatuses", MilitaryStatus.values());
        model.addAttribute("retentionStatuses", RetentionStatus.values());
        model.addAttribute("statuses", AccountStatus.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("filterQuery", candidateFilterQuery(
                query, field, city, education, military, minExperience, retentionStatus, status));
        model.addAttribute("pageTitle", "CV Havuzu");
        return "admin/candidates";
    }

    @GetMapping("/candidates/{id}")
    public String candidateDetail(@PathVariable Long id, Model model) {
        model.addAttribute("candidate", cvUserService.getProfileDetail(id));
        model.addAttribute("loginHistory", auditService.findLoginHistory(id, 8));
        model.addAttribute("loginCount", auditService.countLoginHistory(id));
        model.addAttribute("pageTitle", "CV Detayı");
        return "admin/candidate-detail";
    }

    @PostMapping("/candidates/{id}/unlock")
    public String unlockCandidate(@PathVariable Long id,
                                  @AuthenticationPrincipal AccountUserDetails principal,
                                  HttpServletRequest request,
                                  RedirectAttributes redirectAttributes) {
        try {
            cvUserService.unlockUser(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "Hesabın blokesi kaldırıldı. Kullanıcı tekrar giriş yapabilir.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/candidates/" + id;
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
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("type", type != null ? type.name() : null);
        model.addAttribute("filterQuery", PagingUtils.filterQuery(filters));
        model.addAttribute("pageTitle", "Denetim Kayıtları");
        return "admin/audits";
    }

    @GetMapping("/export/candidates.csv")
    public void exportCandidates(@AuthenticationPrincipal AccountUserDetails principal,
                                 HttpServletRequest request,
                                 HttpServletResponse response) throws IOException {
        List<CvUserFileRecord> records = cvUserService.exportRecords(principal.getId());
        prepareCsvResponse(response, "candidates.csv");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        cvUserCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), "candidates.csv", records.size(), request.getRemoteAddr());
    }

    private void prepareCsvResponse(HttpServletResponse response, String fileName) {
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
    }

    private String candidateFilterQuery(String query, JobField field, City city, EducationLevel education,
                                        MilitaryStatus military, Integer minExperience,
                                        RetentionStatus retentionStatus, AccountStatus status) {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("query", query);
        filters.put("field", field != null ? field.name() : null);
        filters.put("city", city != null ? city.name() : null);
        filters.put("education", education != null ? education.name() : null);
        filters.put("military", military != null ? military.name() : null);
        filters.put("minExperience", minExperience != null ? minExperience.toString() : null);
        filters.put("retentionStatus", retentionStatus != null ? retentionStatus.name() : null);
        filters.put("status", status != null ? status.name() : null);
        return PagingUtils.filterQuery(filters);
    }
}
