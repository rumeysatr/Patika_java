package com.patika.jobfinder.web;

import java.util.LinkedHashMap;
import java.util.Map;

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

import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.dto.ApplicationForm;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.dto.JobSeekerDetail;
import com.patika.jobfinder.dto.ProfileUpdateRequest;
import com.patika.jobfinder.exception.BusinessException;
import com.patika.jobfinder.security.AccountUserDetails;
import com.patika.jobfinder.service.DashboardService;
import com.patika.jobfinder.service.JobApplicationService;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.JobSeekerService;
import com.patika.jobfinder.service.command.ProfileUpdateCommand;
import com.patika.jobfinder.util.PagingUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/seeker")
public class SeekerController {

    private final DashboardService dashboardService;
    private final JobSeekerService jobSeekerService;
    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;

    public SeekerController(DashboardService dashboardService,
                            JobSeekerService jobSeekerService,
                            JobPostingService jobPostingService,
                            JobApplicationService jobApplicationService) {
        this.dashboardService = dashboardService;
        this.jobSeekerService = jobSeekerService;
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.seekerDashboard(principal.getId()));
        model.addAttribute("pageTitle", "İş Arayan Paneli");
        return "seeker/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareProfileModel(principal, model, null);
        return "seeker/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal AccountUserDetails principal,
                                @Valid @ModelAttribute("form") ProfileUpdateRequest form,
                                BindingResult bindingResult,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (bindingResult.hasErrors()) {
            prepareProfileModel(principal, model, form);
            return "seeker/profile";
        }
        try {
            jobSeekerService.updateProfile(new ProfileUpdateCommand(
                    principal.getId(), form.getFirstName(), form.getLastName(), form.getEmail(),
                    form.getPhone(), form.getCity(), form.getField(), form.getExperienceYears(),
                    form.getEducationLevel(), form.getMilitaryStatus(), form.getSkills(),
                    form.getWorkExperience(), form.getAbout()),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Profiliniz güncellendi.");
            return "redirect:/seeker/profile";
        } catch (BusinessException ex) {
            prepareProfileModel(principal, model, form);
            model.addAttribute("formError", ex.getMessage());
            return "seeker/profile";
        }
    }

    @GetMapping("/jobs")
    public String jobs(@AuthenticationPrincipal AccountUserDetails principal,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(required = false) String query,
                       @RequestParam(required = false) JobField field,
                       @RequestParam(required = false) City city,
                       @RequestParam(required = false) EmploymentType employmentType,
                       @RequestParam(defaultValue = "false") boolean suitable,
                       Model model) {
        JobSeeker seeker = jobSeekerService.getEntity(principal.getId());
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("jobs", jobPostingService.findOpenPostingViews(
                seeker, query, field, city, employmentType, suitable, pageable));
        model.addAttribute("query", query);
        model.addAttribute("selectedField", field);
        model.addAttribute("selectedCity", city);
        model.addAttribute("selectedEmploymentType", employmentType);
        model.addAttribute("suitable", suitable);
        model.addAttribute("fields", JobField.values());
        model.addAttribute("cities", City.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("size", safeSize);
        model.addAttribute("filterQuery", jobFilterQuery(query, field, city, employmentType, suitable));
        model.addAttribute("pageTitle", "İş İlanları");
        return "seeker/jobs";
    }

    @GetMapping("/jobs/{id}")
    public String jobDetail(@AuthenticationPrincipal AccountUserDetails principal,
                            @PathVariable Long id,
                            Model model) {
        prepareJobDetailModel(principal, id, model, null, null, new ApplicationForm());
        return "seeker/job-detail";
    }

    @PostMapping("/jobs/{id}/apply")
    public String apply(@AuthenticationPrincipal AccountUserDetails principal,
                        @PathVariable Long id,
                        @Valid @ModelAttribute("form") ApplicationForm form,
                        BindingResult bindingResult,
                        HttpServletRequest request,
                        RedirectAttributes redirectAttributes,
                        Model model) {
        if (bindingResult.hasErrors()) {
            prepareJobDetailModel(principal, id, model, null, null, form);
            return "seeker/job-detail";
        }
        try {
            var application = jobApplicationService.apply(
                    id, principal.getId(), form.getCoverLetter(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "Başvurunuz alındı. Başvuru no: " + application.getReferenceNo() + ".");
            return "redirect:/seeker/applications";
        } catch (BusinessException ex) {
            prepareJobDetailModel(principal, id, model, ex.getMessage(), null, form);
            return "seeker/job-detail";
        }
    }

    @GetMapping("/applications")
    public String applications(@AuthenticationPrincipal AccountUserDetails principal,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               @RequestParam(required = false) ApplicationStatus status,
                               Model model) {
        int safeSize = PagingUtils.safeSize(size);
        Pageable pageable = PagingUtils.pageable(page, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        model.addAttribute("applications", jobApplicationService.findForSeeker(principal.getId(), status, pageable));
        model.addAttribute("statuses", ApplicationStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("size", safeSize);
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("status", status != null ? status.name() : null);
        model.addAttribute("filterQuery", PagingUtils.filterQuery(filters));
        model.addAttribute("pageTitle", "Başvurularım");
        return "seeker/applications";
    }

    @PostMapping("/applications/{id}/withdraw")
    public String withdraw(@AuthenticationPrincipal AccountUserDetails principal,
                           @PathVariable Long id,
                           HttpServletRequest request,
                           RedirectAttributes redirectAttributes) {
        try {
            jobApplicationService.withdraw(id, principal.getId(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "Başvurunuz geri çekildi.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/seeker/applications";
    }

    private void prepareProfileModel(AccountUserDetails principal, Model model, ProfileUpdateRequest form) {
        JobSeekerDetail detail = jobSeekerService.getProfileDetail(principal.getId());
        if (form == null) {
            form = toProfileForm(detail);
        }
        model.addAttribute("profile", detail);
        model.addAttribute("form", form);
        model.addAttribute("cities", City.values());
        model.addAttribute("fields", JobField.values());
        model.addAttribute("educationLevels", EducationLevel.values());
        model.addAttribute("militaryStatuses", MilitaryStatus.values());
        model.addAttribute("pageTitle", "Profilim");
    }

    private void prepareJobDetailModel(AccountUserDetails principal, Long postingId, Model model,
                                       String formError, String error, ApplicationForm form) {
        JobSeeker seeker = jobSeekerService.getEntity(principal.getId());
        JobPostingView posting = jobPostingService.getPostingForSeeker(postingId, seeker);
        JobApplicationView existingApplication = jobApplicationService
                .findByPostingAndApplicant(postingId, principal.getId())
                .orElse(null);
        model.addAttribute("posting", posting);
        model.addAttribute("existingApplication", existingApplication);
        model.addAttribute("form", form);
        model.addAttribute("formError", formError);
        model.addAttribute("error", error);
        model.addAttribute("pageTitle", posting.title());
    }

    private ProfileUpdateRequest toProfileForm(JobSeekerDetail detail) {
        ProfileUpdateRequest form = new ProfileUpdateRequest();
        form.setFirstName(detail.firstName());
        form.setLastName(detail.lastName());
        form.setEmail(detail.email());
        form.setPhone(detail.phone());
        form.setCity(detail.city());
        form.setField(detail.field());
        form.setExperienceYears(detail.experienceYears());
        form.setEducationLevel(detail.educationLevel());
        form.setMilitaryStatus(detail.militaryStatus());
        form.setSkills(detail.skills());
        form.setWorkExperience(detail.workExperience());
        form.setAbout(detail.about());
        return form;
    }

    private String jobFilterQuery(String query, JobField field, City city,
                                  EmploymentType employmentType, boolean suitable) {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("query", query);
        filters.put("field", field != null ? field.name() : null);
        filters.put("city", city != null ? city.name() : null);
        filters.put("employmentType", employmentType != null ? employmentType.name() : null);
        if (suitable) {
            filters.put("suitable", "true");
        }
        return PagingUtils.filterQuery(filters);
    }
}
