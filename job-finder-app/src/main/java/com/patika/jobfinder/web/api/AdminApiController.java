package com.patika.jobfinder.web.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.AuditEventType;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;
import com.patika.jobfinder.domain.enums.PostingStatus;
import com.patika.jobfinder.dto.AdminDashboard;
import com.patika.jobfinder.dto.AuditView;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.dto.JobSeekerDetail;
import com.patika.jobfinder.dto.JobSeekerSummary;
import com.patika.jobfinder.dto.LoginEventView;
import com.patika.jobfinder.dto.PageResponse;
import com.patika.jobfinder.security.AccountUserDetails;
import com.patika.jobfinder.service.AuditService;
import com.patika.jobfinder.service.DashboardService;
import com.patika.jobfinder.service.JobApplicationService;
import com.patika.jobfinder.service.JobPostingService;
import com.patika.jobfinder.service.JobSeekerService;
import com.patika.jobfinder.util.PagingUtils;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin API", description = "Read-only reporting endpoints for the company administrator")
public class AdminApiController {

    private final DashboardService dashboardService;
    private final JobSeekerService jobSeekerService;
    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;
    private final AuditService auditService;

    public AdminApiController(DashboardService dashboardService,
                              JobSeekerService jobSeekerService,
                              JobPostingService jobPostingService,
                              JobApplicationService jobApplicationService,
                              AuditService auditService) {
        this.dashboardService = dashboardService;
        this.jobSeekerService = jobSeekerService;
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Company dashboard metrics",
            description = "Candidate count, open postings, applications, login count and field distribution.")
    public AdminDashboard dashboard(@AuthenticationPrincipal AccountUserDetails principal) {
        return dashboardService.adminDashboard(principal.getId());
    }

    @GetMapping("/candidates")
    @Operation(summary = "List or filter candidates",
            description = "Paged candidate pool with text, field, city, education, military, experience and status filters.")
    public PageResponse<JobSeekerSummary> candidates(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size: 5, 10, 20 or 50") @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) JobField field,
            @RequestParam(required = false) City city,
            @RequestParam(required = false) EducationLevel education,
            @RequestParam(required = false) MilitaryStatus military,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false) AccountStatus status) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.by(Sort.Direction.ASC, "id"));
        return PageResponse.from(jobSeekerService.findCandidateViews(
                principal.getId(), query, field, city, education, military, minExperience, status, pageable));
    }

    @GetMapping("/candidates/{id}")
    @Operation(summary = "Candidate detail", description = "Profile, skills, work experience. Password is always masked.")
    public JobSeekerDetail candidate(@PathVariable Long id) {
        return jobSeekerService.getProfileDetail(id);
    }

    @GetMapping("/candidates/{id}/applications")
    @Operation(summary = "Candidate applications", description = "Paged application history for one candidate.")
    public PageResponse<JobApplicationView> candidateApplications(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) ApplicationStatus status) {
        jobSeekerService.getEntity(id);
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(jobApplicationService.findForSeeker(id, status, pageable));
    }

    @GetMapping("/postings")
    @Operation(summary = "List or filter job postings", description = "Paged posting list with company filters.")
    public PageResponse<JobPostingView> postings(
            @AuthenticationPrincipal AccountUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) JobField field,
            @RequestParam(required = false) City city,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) PostingStatus status) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(jobPostingService.findAdminPostingViews(
                principal.getId(), query, field, city, employmentType, status, pageable));
    }

    @GetMapping("/postings/{id}")
    @Operation(summary = "Job posting detail", description = "Posting details and application count.")
    public JobPostingView posting(@PathVariable Long id) {
        return jobPostingService.getAdminPostingView(id);
    }

    @GetMapping("/applications")
    @Operation(summary = "List applications", description = "Paged applications with status and posting filters.")
    public PageResponse<JobApplicationView> applications(
            @AuthenticationPrincipal AccountUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Long postingId) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(jobApplicationService.findForAdmin(
                principal.getId(), status, postingId, pageable));
    }

    @GetMapping("/logins/today")
    @Operation(summary = "Today's job seeker logins", description = "Job seekers who authenticated since midnight.")
    public PageResponse<LoginEventView> todayLogins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PagingUtils.pageable(page, PagingUtils.safeSize(size), Sort.unsorted());
        return PageResponse.from(auditService.findTodaySeekerLogins(pageable));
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
