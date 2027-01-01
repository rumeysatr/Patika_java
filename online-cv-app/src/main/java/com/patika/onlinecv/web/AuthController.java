package com.patika.onlinecv.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.dto.RegisterRequest;
import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.security.AccountUserDetails;
import com.patika.onlinecv.service.AuthService;
import com.patika.onlinecv.service.command.RegisterCommand;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AccountUserDetails principal) {
        if (principal != null) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(@AuthenticationPrincipal AccountUserDetails principal, Model model) {
        if (principal != null) {
            return "redirect:/";
        }
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegisterRequest());
        }
        addFormOptions(model);
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterRequest form,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes,
                           HttpServletRequest request,
                           Model model) {
        if (!bindingResult.hasErrors() && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Şifreler eşleşmiyor.");
        }
        if (bindingResult.hasErrors()) {
            addFormOptions(model);
            return "auth/register";
        }

        try {
            authService.register(new RegisterCommand(
                    form.getFirstName(), form.getLastName(), form.getUsername(), form.getEmail(),
                    form.getPhone(), form.getCity(), form.getField(), form.getHeadline(),
                    form.getExperienceYears(), form.getEducationLevel(), form.getSchoolName(),
                    form.getDepartmentName(), form.getGraduationYear(), form.getMilitaryStatus(),
                    form.getSkills(), form.getLanguages(), form.getCertificates(),
                    form.getWorkExperience(), form.getSummary(), form.getRetentionPeriod(),
                    form.isKvkkConsent(), form.getPassword()),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "Hesabınız oluşturuldu. Şimdi giriş yapabilirsiniz.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            bindingResult.reject("register.failed", ex.getMessage());
            addFormOptions(model);
            return "auth/register";
        }
    }

    private void addFormOptions(Model model) {
        model.addAttribute("cities", City.values());
        model.addAttribute("fields", JobField.values());
        model.addAttribute("educationLevels", EducationLevel.values());
        model.addAttribute("militaryStatuses", MilitaryStatus.values());
        model.addAttribute("retentionPeriods", CvRetentionPeriod.values());
    }
}
