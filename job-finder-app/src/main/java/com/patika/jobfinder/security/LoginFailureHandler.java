package com.patika.jobfinder.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.patika.jobfinder.service.AuthService;
import com.patika.jobfinder.service.result.LoginOutcome;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Turns Spring Security authentication failures into user-friendly redirects with the
 * remaining login attempts. Three bad passwords block the job seeker account.
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginFailureHandler.class);

    private final AuthService authService;

    public LoginFailureHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        String username = request.getParameter("username");
        String ipAddress = request.getRemoteAddr();
        String redirect = "/login?error=1";

        if (exception instanceof LockedException) {
            redirect = "/login?locked=1";
        } else if (exception instanceof DisabledException) {
            redirect = "/login?disabled=1";
        } else if (exception instanceof BadCredentialsException) {
            try {
                LoginOutcome outcome = authService.recordFailedLogin(username, ipAddress);
                if (outcome.blocked()) {
                    redirect = "/login?locked=1";
                } else if (outcome.remainingAttempts() != null) {
                    redirect = "/login?error=1&remaining=" + outcome.remainingAttempts();
                }
            } catch (RuntimeException ex) {
                log.error("Could not record failed login for {}: {}", username, ex.getMessage());
            }
        }

        response.sendRedirect(request.getContextPath() + redirect);
    }
}
