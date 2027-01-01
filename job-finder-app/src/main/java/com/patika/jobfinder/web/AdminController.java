package com.patika.jobfinder.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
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

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.JobPostingForm;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.security.AccountUserDetails;
import com.patika.jobfinder.service.AuditService;
import com.patika.jobfinder.service.DashboardService;
import com.patika.jobfinder.service.JobApplicationFileRecord;
import com.patika.jobfinder.service.JobApplicationService;
import com.patika.jobfinder.service.JobPostingFileRecord;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.JobSeekerFileRecord;
import com.patika.jobfinder.service.JobSeekerService;
import com.patika.jobfinder.service.command.JobPostingCommand;
import com.patika.jobfinder.service.export.JobApplicationCsvExporter;
import com.patika.jobfinder.service.export.JobPostingCsvExporter;
import com.patika.jobfinder.service.export.JobSeekerCsvExporter;
import com.patika.jobfinder.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final JobSeekerService jobSeekerService;
    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;
    private final AuditService auditService;
    private final JobSeekerCsvExporter jobSeekerCsvExporter;
    private final JobPostingCsvExporter jobPostingCsvExporter;
    private final JobApplicationCsvExporter jobApplicationCsvExporter;

    public AdminController(DashboardService dashboardService,
                           JobSeekerService jobSeekerService,
                           JobPostingService jobPostingService,
                           JobApplicationService jobApplicationService,
                           AuditService auditService,
                           JobSeekerCsvExporter jobSeekerCsvExporter,
                           JobPostingCsvExporter jobPostingCsvExporter,
                           JobApplicationCsvExporter jobApplicationCsvExporter) {
        this.dashboardService = dashboardService;
        this.jobSeekerService = jobSeekerService;
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
        this.auditService = auditService;
        this.jobSeekerCsvExporter = jobSeekerCsvExporter;
        this.jobPostingCsvExporter = jobPostingCsvExporter;
        this.jobApplicationCsvExporter = jobApplicationCsvExporter;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.adminDashboard(principal.getId()));
        model.addAttribute("pageTitle", "Şirket Paneli");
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
                             @RequestParam(required = false) AccountStatus status,
                             Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.ASC, "id"));
        model.addAttribute("candidates", jobSeekerService.findCandidateViews(
                principal.getId(), query, field, city, education, military, minExperience, status, pageable));
        model.addAttribute("query", query);
        model.addAttribute("selectedField", field);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedEducation", education);
        model.addAttribute("selectedMilitary", military);
        model.addAttribute("minExperience", minExperience);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("fields", JobField.values());
        model.addAttribute("cities", City.values());
        model.addAttribute("educationLevels", EducationLevel.values());
        model.addAttribute("militaryStatuses", MilitaryStatus.values());
        model.addAttribute("statuses", AccountStatus.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("filterQuery", candidateFilterQuery(
                query, field, city, education, military, minExperience, status));
        model.addAttribute("pageTitle", "Aday Havuzu");
        return "admin/candidates";
    }

    @GetMapping("/candidates/{id}")
    public String candidateDetail(@PathVariable Long id,
                                  @RequestParam(defaultValue = "0") int page,
                                  Model model) {
        model.addAttribute("candidate", jobSeekerService.getProfileDetail(id));
        model.addAttribute("applications", jobApplicationService.findForSeeker(
                id, null, PagingUtils.pageable(page, 8, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("loginHistory", auditService.findLoginHistory(id, 8));
        model.addAttribute("loginCount", auditService.countLoginHistory(id));
        model.addAttribute("applicationsBasePath", "/admin/candidates/" + id);
        model.addAttribute("pageTitle", "Aday Detayı");
        return "admin/candidate-detail";
    }

    @PostMapping("/candidates/{id}/unlock")
    public String unlockCandidate(@PathVariable Long id,
                                  @AuthenticationPrincipal AccountUserDetails principal,
                                  HttpServletRequest request,
                                  RedirectAttributes redirectAttributes) {
        try {
            jobSeekerService.unlockSeeker(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "Hesabın blokesi kaldırıldı. İş arayan tekrar giriş yapabilir.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/candidates/" + id;
    }

    @GetMapping("/postings")
    public String postings(@AuthenticationPrincipal AccountUserDetails principal,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "10") int size,
                           @RequestParam(required = false) String query,
                           @RequestParam(required = false) JobField field,
                           @RequestParam(required = false) City city,
                           @RequestParam(required = false) EmploymentType employmentType,
                           @RequestParam(required = false) PostingStatus status,
                           Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("postings", jobPostingService.findAdminPostingViews(
                principal.getId(), query, field, city, employmentType, status, pageable));
        model.addAttribute("query", query);
        model.addAttribute("selectedField", field);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedEmploymentType", employmentType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("fields", JobField.values());
        model.addAttribute("cities", City.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("statuses", PostingStatus.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("filterQuery", postingFilterQuery(query, field, city, employmentType, status));
        model.addAttribute("pageTitle", "İlanlar");
        return "admin/postings";
    }

    @GetMapping("/postings/new")
    public String newPostingForm(Model model) {
        model.addAttribute("form", new JobPostingForm());
        model.addAttribute("editing", false);
        model.addAttribute("formAction", "/admin/postings");
        preparePostingFormModel(model);
        model.addAttribute("pageTitle", "Yeni İlan");
        return "admin/posting-form";
    }

    @PostMapping("/postings")
    public String createPosting(@Valid @ModelAttribute("form") JobPostingForm form,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal AccountUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            model.addAttribute("formAction", "/admin/postings");
            preparePostingFormModel(model);
            model.addAttribute("pageTitle", "Yeni İlan");
            return "admin/posting-form";
        }
        try {
            JobPostingView created = toView(jobPostingService.create(toCommand(null, form),
                    principal.getUsername(), request.getRemoteAddr()));
            redirectAttributes.addFlashAttribute("success", "İlan yayınlandı.");
            return "redirect:/admin/postings/" + created.id();
        } catch (BusinessException ex) {
            model.addAttribute("editing", false);
            model.addAttribute("formAction", "/admin/postings");
            model.addAttribute("formError", ex.getMessage());
            preparePostingFormModel(model);
            model.addAttribute("pageTitle", "Yeni İlan");
            return "admin/posting-form";
        }
    }

    @GetMapping("/postings/{id}/edit")
    public String editPostingForm(@PathVariable Long id, Model model) {
        JobPostingView posting = jobPostingService.getAdminPostingView(id);
        model.addAttribute("posting", posting);
        model.addAttribute("form", toPostingForm(posting));
        model.addAttribute("editing", true);
        model.addAttribute("formAction", "/admin/postings/" + id + "/edit");
        preparePostingFormModel(model);
        model.addAttribute("pageTitle", "İlan Düzenle");
        return "admin/posting-form";
    }

    @PostMapping("/postings/{id}/edit")
    public String updatePosting(@PathVariable Long id,
                                @Valid @ModelAttribute("form") JobPostingForm form,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal AccountUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("posting", jobPostingService.getAdminPostingView(id));
            model.addAttribute("editing", true);
            model.addAttribute("formAction", "/admin/postings/" + id + "/edit");
            preparePostingFormModel(model);
            model.addAttribute("pageTitle", "İlan Düzenle");
            return "admin/posting-form";
        }
        try {
            jobPostingService.update(id, toCommand(id, form), principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İlan güncellendi.");
            return "redirect:/admin/postings/" + id;
        } catch (BusinessException ex) {
            model.addAttribute("posting", jobPostingService.getAdminPostingView(id));
            model.addAttribute("editing", true);
            model.addAttribute("formAction", "/admin/postings/" + id + "/edit");
            model.addAttribute("formError", ex.getMessage());
            preparePostingFormModel(model);
            model.addAttribute("pageTitle", "İlan Düzenle");
            return "admin/posting-form";
        }
    }

    @GetMapping("/postings/{id}")
    public String postingDetail(@PathVariable Long id, Model model) {
        model.addAttribute("posting", jobPostingService.getAdminPostingView(id));
        model.addAttribute("applications", jobApplicationService.findByPosting(id));
        model.addAttribute("pageTitle", "İlan Detayı");
        return "admin/posting-detail";
    }

    @PostMapping("/postings/{id}/close")
    public String closePosting(@PathVariable Long id,
                               @AuthenticationPrincipal AccountUserDetails principal,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        try {
            jobPostingService.close(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İlan kapatıldı.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/postings/" + id;
    }

    @PostMapping("/postings/{id}/reopen")
    public String reopenPosting(@PathVariable Long id,
                                @AuthenticationPrincipal AccountUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        try {
            jobPostingService.reopen(id, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "İlan yeniden açıldı.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/postings/" + id;
    }

    @GetMapping("/applications")
    public String applications(@AuthenticationPrincipal AccountUserDetails principal,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(required = false) ApplicationStatus status,
                               @RequestParam(required = false) Long postingId,
                               Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("applications", jobApplicationService.findForAdmin(
                principal.getId(), status, postingId, pageable));
        model.addAttribute("statuses", ApplicationStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPostingId", postingId);
        model.addAttribute("postingOptions", jobPostingService.findAllPostingOptions(principal.getId()));
        model.addAttribute("size", safeSize);
        model.addAttribute("filterQuery", applicationFilterQuery(status, postingId));
        model.addAttribute("pageTitle", "Başvurular");
        return "admin/applications";
    }

    @PostMapping("/applications/{id}/status")
    public String updateApplicationStatus(@PathVariable Long id,
                                          @RequestParam ApplicationStatus status,
                                          @AuthenticationPrincipal AccountUserDetails principal,
                                          HttpServletRequest request,
                                          RedirectAttributes redirectAttributes) {
        try {
            jobApplicationService.updateStatus(id, status, principal.getUsername(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Başvuru durumu güncellendi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/applications";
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
        List<JobSeekerFileRecord> records = jobSeekerService.exportRecords(principal.getId());
        prepareCsvResponse(response, "candidates.csv");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        jobSeekerCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), "candidates.csv", records.size(), request.getRemoteAddr());
    }

    @GetMapping("/export/postings.csv")
    public void exportPostings(@AuthenticationPrincipal AccountUserDetails principal,
                               HttpServletRequest request,
                               HttpServletResponse response) throws IOException {
        List<JobPostingFileRecord> records = jobPostingService.exportRecords(principal.getId());
        prepareCsvResponse(response, "postings.csv");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        jobPostingCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), "postings.csv", records.size(), request.getRemoteAddr());
    }

    @GetMapping("/export/applications.csv")
    public void exportApplications(@AuthenticationPrincipal AccountUserDetails principal,
                                   HttpServletRequest request,
                                   HttpServletResponse response) throws IOException {
        List<JobApplicationFileRecord> records = jobApplicationService.exportRecords(principal.getId());
        prepareCsvResponse(response, "applications.csv");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        jobApplicationCsvExporter.export(writer, records);
        writer.flush();
        auditService.recordExport(principal.getUsername(), "applications.csv", records.size(), request.getRemoteAddr());
    }

    private void prepareCsvResponse(HttpServletResponse response, String fileName) {
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
    }

    private void preparePostingFormModel(Model model) {
        model.addAttribute("fields", JobField.values());
        model.addAttribute("cities", City.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("educationLevels", EducationLevel.values());
    }

    private JobPostingCommand toCommand(Long postingId, JobPostingForm form) {
        return new JobPostingCommand(
                postingId, form.getTitle(), form.getField(), form.getCity(), form.getEmploymentType(),
                form.getMinExperienceYears(), form.getRequiredEducation(), form.isMilitaryRequired(),
                form.getSkills(), form.getDescription(), form.getSalaryMin(), form.getSalaryMax());
    }

    private JobPostingForm toPostingForm(JobPostingView posting) {
        JobPostingForm form = new JobPostingForm();
        form.setTitle(posting.title());
        form.setField(posting.field());
        form.setCity(posting.city());
        form.setEmploymentType(posting.employmentType());
        form.setMinExperienceYears(posting.minExperienceYears());
        form.setRequiredEducation(posting.requiredEducation());
        form.setMilitaryRequired(posting.militaryRequired());
        form.setSkills(posting.skills());
        form.setDescription(posting.description());
        form.setSalaryMin(posting.salaryMin());
        form.setSalaryMax(posting.salaryMax());
        return form;
    }

    private JobPostingView toView(com.patika.jobfinder.domain.JobPosting posting) {
        return jobPostingService.getAdminPostingView(posting.getId());
    }

    private String candidateFilterQuery(String query, JobField field, City city, EducationLevel education,
                                        MilitaryStatus military, Integer minExperience, AccountStatus status) {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("query", query);
        filters.put("field", field != null ? field.name() : null);
        filters.put("city", city != null ? city.name() : null);
        filters.put("education", education != null ? education.name() : null);
        filters.put("military", military != null ? military.name() : null);
        filters.put("minExperience", minExperience != null ? minExperience.toString() : null);
        filters.put("status", status != null ? status.name() : null);
        return PagingUtils.filterQuery(filters);
    }

    private String postingFilterQuery(String query, JobField field, City city,
                                      EmploymentType employmentType, PostingStatus status) {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("query", query);
        filters.put("field", field != null ? field.name() : null);
        filters.put("city", city != null ? city.name() : null);
        filters.put("employmentType", employmentType != null ? employmentType.name() : null);
        filters.put("status", status != null ? status.name() : null);
        return PagingUtils.filterQuery(filters);
    }

    private String applicationFilterQuery(ApplicationStatus status, Long postingId) {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("status", status != null ? status.name() : null);
        filters.put("postingId", postingId != null ? postingId.toString() : null);
        return PagingUtils.filterQuery(filters);
    }
}
