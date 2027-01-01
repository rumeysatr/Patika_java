package com.patika.onlinecv.web.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.AuditEventType;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.dto.AdminDashboard;
import com.patika.onlinecv.dto.AuditView;
import com.patika.onlinecv.dto.CvUserDetail;
import com.patika.onlinecv.dto.CvUserSummary;
import com.patika.onlinecv.dto.LoginEventView;
import com.patika.onlinecv.dto.PageResponse;
import com.patika.onlinecv.security.AccountUserDetails;
import com.patika.onlinecv.service.AuditService;
import com.patika.onlinecv.service.CvUserService;
import com.patika.onlinecv.service.DashboardService;
import com.patika.onlinecv.util.PagingUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin API", description = "Read-only reporting endpoints for HR")
public class AdminApiController {

    private final DashboardService dashboardService;
    private final CvUserService cvUserService;
    private final AuditService auditService;

    public AdminApiController(DashboardService dashboardService,
                              CvUserService cvUserService,
                              AuditService auditService) {
        this.dashboardService = dashboardService;
        this.cvUserService = cvUserService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "HR dashboard metrics",
            description = "User counts, KVKK retention states, average experience, field distribution and recent logins.")
    public AdminDashboard dashboard(@AuthenticationPrincipal AccountUserDetails principal) {
        return dashboardService.adminDashboard(principal.getId());
    }

    @GetMapping("/candidates")
    @Operation(summary = "List or filter CV users",
            description = "Paged CV pool with text, field, city, education, military, minimum experience, "
                    + "KVKK retention status and account status filters.")
    public PageResponse<CvUserSummary> candidates(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size: 5, 10, 20 or 50") @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) JobField field,
            @RequestParam(required = false) City city,
            @RequestParam(required = false) EducationLevel education,
            @RequestParam(required = false) MilitaryStatus military,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false) RetentionStatus retentionStatus,
            @RequestParam(required = false) AccountStatus status) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.by(Sort.Direction.ASC, "id"));
        return PageResponse.from(cvUserService.findCandidateViews(
                principal.getId(), query, field, city, education, military, minExperience,
                retentionStatus, status, pageable));
    }

    @GetMapping("/candidates/{id}")
    @Operation(summary = "CV detail", description = "Full CV content, scores and KVKK retention info. Password is always masked.")
    public CvUserDetail candidate(@PathVariable Long id) {
        return cvUserService.getProfileDetail(id);
    }

    @GetMapping("/logins/today")
    @Operation(summary = "Today's user logins", description = "CV users who authenticated since midnight.")
    public PageResponse<LoginEventView> todayLogins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findTodayUserLogins(pageable));
    }

    @GetMapping("/audits")
    @Operation(summary = "Audit trail", description = "Paged audit events, optionally filtered by event type.")
    public PageResponse<AuditView> audits(
            @Parameter(description = "Optional audit event type filter") @RequestParam(required = false) AuditEventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findAudits(type, pageable));
    }
}
