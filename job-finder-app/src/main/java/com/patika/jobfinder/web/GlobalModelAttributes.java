package com.patika.jobfinder.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.patika.jobfinder.security.AccountUserDetails;

/**
 * Adds the logged-in display name, role and a localized "today" label to every MVC view.
 */
@ControllerAdvice
public class GlobalModelAttributes {

    private static final DateTimeFormatter TODAY_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr-TR"));

    @ModelAttribute
    public void addCommonAttributes(Authentication authentication, Model model) {
        if (authentication != null && authentication.getPrincipal() instanceof AccountUserDetails user) {
            model.addAttribute("currentUserDisplayName", user.getDisplayName());
            model.addAttribute("currentUserRole", user.getRole());
        } else {
            model.addAttribute("currentUserDisplayName", "");
            model.addAttribute("currentUserRole", null);
        }
        model.addAttribute("todayLabel", LocalDate.now().format(TODAY_FORMAT));
    }
}
