package com.patika.hr.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.patika.hr.domain.enums.Department;
import com.patika.hr.dto.RegisterRequest;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.security.AccountUserDetails;
import com.patika.hr.service.AuthService;
import com.patika.hr.service.command.RegisterCommand;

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
        model.addAttribute("departments", Department.values());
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
            model.addAttribute("departments", Department.values());
            return "auth/register";
        }

        try {
            authService.register(new RegisterCommand(
                    form.getFullName(), form.getUsername(), form.getEmail(),
                    form.getDepartment(), form.getPosition(), form.getPassword()),
                    request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("success",
                    "Hesabınız oluşturuldu. Şimdi giriş yapabilirsiniz.");
            return "redirect:/login";
        } catch (BusinessException ex) {
            bindingResult.reject("register.failed", ex.getMessage());
            model.addAttribute("departments", Department.values());
            return "auth/register";
        }
    }
}
