package com.patika.onlinecv.web;

import java.io.IOException;
import java.io.PrintWriter;

import org.springframework.http.HttpHeaders;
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

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.dto.CvUserDetail;
import com.patika.onlinecv.dto.ProfileUpdateRequest;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.security.AccountUserDetails;
import com.patika.onlinecv.service.AuditService;
import com.patika.onlinecv.service.CvUserService;
import com.patika.onlinecv.service.DashboardService;
import com.patika.onlinecv.service.command.ProfileUpdateCommand;
import com.patika.onlinecv.service.command.RetentionRenewCommand;
import com.patika.onlinecv.service.document.CvDocumentService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/user")
public class UserController {

    private final DashboardService dashboardService;
    private final CvUserService cvUserService;
    private final CvDocumentService cvDocumentService;
    private final AuditService auditService;

    public UserController(DashboardService dashboardService,
                          CvUserService cvUserService,
                          CvDocumentService cvDocumentService,
                          AuditService auditService) {
        this.dashboardService = dashboardService;
        this.cvUserService = cvUserService;
        this.cvDocumentService = cvDocumentService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardService.userDashboard(principal.getId()));
        model.addAttribute("retentionPeriods", CvRetentionPeriod.values());
        model.addAttribute("pageTitle", "Kullanıcı Paneli");
        return "user/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        prepareProfileModel(principal, model, null);
        return "user/profile";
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
            return "user/profile";
        }
        try {
            cvUserService.updateProfile(new ProfileUpdateCommand(
                    principal.getId(), form.getFirstName(), form.getLastName(), form.getEmail(),
                    form.getPhone(), form.getCity(), form.getField(), form.getHeadline(),
                    form.getExperienceYears(), form.getEducationLevel(), form.getSchoolName(),
                    form.getDepartmentName(), form.getGraduationYear(), form.getMilitaryStatus(),
                    form.getSkills(), form.getLanguages(), form.getCertificates(),
                    form.getWorkExperience(), form.getSummary(), form.getRetentionPeriod()),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success", "CV bilgileriniz güncellendi.");
            return "redirect:/user/profile";
        } catch (BusinessException ex) {
            prepareProfileModel(principal, model, form);
            model.addAttribute("formError", ex.getMessage());
            return "user/profile";
        }
    }

    @GetMapping("/cv")
    public String cvPreview(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        model.addAttribute("cv", cvUserService.getProfileDetail(principal.getId()));
        model.addAttribute("pageTitle", "CV Önizleme");
        return "user/cv-preview";
    }

    @GetMapping("/cv/download")
    public void downloadCv(@AuthenticationPrincipal AccountUserDetails principal,
                           HttpServletRequest request,
                           HttpServletResponse response) throws IOException {
        CvUser user = cvUserService.getEntity(principal.getId());
        String content = cvDocumentService.generate(user);
        String fileName = cvDocumentService.fileName(user);

        response.setContentType("text/plain; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
        PrintWriter writer = response.getWriter();
        writer.write('\uFEFF');
        writer.write(content);
        writer.flush();
        auditService.recordCvDownloaded(user, request.getRemoteAddr());
    }

    @PostMapping("/retention")
    public String renewRetention(@AuthenticationPrincipal AccountUserDetails principal,
                                 @RequestParam(required = false) CvRetentionPeriod retentionPeriod,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes) {
        try {
            cvUserService.renewRetention(new RetentionRenewCommand(principal.getId(), retentionPeriod),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "KVKK saklama süreniz yenilendi. Yeni tarihi panelinizde görebilirsiniz.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/user/dashboard";
    }

    private void prepareProfileModel(AccountUserDetails principal, Model model, ProfileUpdateRequest form) {
        CvUserDetail detail = cvUserService.getProfileDetail(principal.getId());
        if (form == null) {
            form = toProfileForm(detail);
        }
        model.addAttribute("profile", detail);
        model.addAttribute("form", form);
        model.addAttribute("cities", City.values());
        model.addAttribute("fields", JobField.values());
        model.addAttribute("educationLevels", EducationLevel.values());
        model.addAttribute("militaryStatuses", MilitaryStatus.values());
        model.addAttribute("retentionPeriods", CvRetentionPeriod.values());
        model.addAttribute("pageTitle", "CV Bilgilerim");
    }

    private ProfileUpdateRequest toProfileForm(CvUserDetail detail) {
        ProfileUpdateRequest form = new ProfileUpdateRequest();
        form.setFirstName(detail.firstName());
        form.setLastName(detail.lastName());
        form.setEmail(detail.email());
        form.setPhone(detail.phone());
        form.setCity(detail.city());
        form.setField(detail.field());
        form.setHeadline(detail.headline());
        form.setExperienceYears(detail.experienceYears());
        form.setEducationLevel(detail.educationLevel());
        form.setSchoolName(detail.schoolName());
        form.setDepartmentName(detail.departmentName());
        form.setGraduationYear(detail.graduationYear());
        form.setMilitaryStatus(detail.militaryStatus());
        form.setSkills(detail.skills());
        form.setLanguages(detail.languages());
        form.setCertificates(detail.certificates());
        form.setWorkExperience(detail.workExperience());
        form.setSummary(detail.summary());
        form.setRetentionPeriod(detail.retentionPeriod());
        return form;
    }
}
