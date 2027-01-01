package com.patika.jobfinder.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.patika.jobfinder.service.AuthService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Redirects authenticated users to their role-specific home and records login activity.
 */
@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(RoleBasedAuthenticationSuccessHandler.class);

    private final AuthService authService;

    public RoleBasedAuthenticationSuccessHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        try {
            authService.recordSuccessfulLogin(authentication.getName(), request.getRemoteAddr());
        } catch (RuntimeException ex) {
            // Login itself succeeded; never block the user because an audit write failed.
            log.error("Could not record login activity for {}: {}", authentication.getName(), ex.getMessage());
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
        String target = isAdmin ? "/admin/dashboard" : "/seeker/dashboard";
        response.sendRedirect(request.getContextPath() + target);
    }
}
