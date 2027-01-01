package com.patika.jobfinder.service;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.ApplicationStatus;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.dto.AdminDashboard;
import com.patika.jobfinder.dto.FieldStat;
import com.patika.jobfinder.dto.JobApplicationView;
import com.patika.jobfinder.dto.JobPostingView;
import com.patika.jobfinder.dto.JobSeekerDashboard;
import com.patika.jobfinder.dto.JobSeekerSummary;
import com.patika.jobfinder.exception.ResourceNotFoundException;
import com.patika.jobfinder.repository.JobApplicationRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;

/**
 * Builds dashboard read models for job seekers and the company admin.
 */
@Service
public class DashboardService {

    private static final int RECENT_LIMIT = 5;
    private static final int RECOMMENDATION_LIMIT = 3;

    private final JobSeekerRepository jobSeekerRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final JobSeekerService jobSeekerService;
    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;
    private final AuditService auditService;

    public DashboardService(JobSeekerRepository jobSeekerRepository,
                            JobApplicationRepository jobApplicationRepository,
                            JobSeekerService jobSeekerService,
                            JobPostingService jobPostingService,
                            JobApplicationService jobApplicationService,
                            AuditService auditService) {
        this.jobSeekerRepository = jobSeekerRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.jobSeekerService = jobSeekerService;
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public JobSeekerDashboard seekerDashboard(Long jobSeekerId) {
        JobSeeker seeker = jobSeekerRepository.findById(jobSeekerId)
                .orElseThrow(() -> new ResourceNotFoundException("İş arayan bulunamadı: " + jobSeekerId));

        long applicationCount = jobApplicationRepository.countByApplicantId(jobSeekerId);
        long activeCount = jobApplicationRepository.countByApplicantIdAndStatusIn(
                jobSeekerId, java.util.EnumSet.of(ApplicationStatus.PENDING, ApplicationStatus.REVIEWING));
        long acceptedCount = jobApplicationRepository.countByApplicantIdAndStatus(
                jobSeekerId, ApplicationStatus.ACCEPTED);
        List<JobApplicationView> recentApplications = jobApplicationService.recentForSeeker(jobSeekerId, RECENT_LIMIT);
        List<JobPostingView> recommendedJobs = jobPostingService.findRecommendedForSeeker(seeker, RECOMMENDATION_LIMIT);

        return new JobSeekerDashboard(
                seeker.getId(),
                seeker.getFullName(),
                seeker.getField().getLabel(),
                seeker.getCity().getLabel(),
                seeker.getExperienceYears(),
                seeker.getEducationLevel().getLabel(),
                seeker.getMilitaryStatus().getLabel(),
                seeker.getSkills(),
                applicationCount,
                activeCount,
                acceptedCount,
                recentApplications,
                recommendedJobs,
                seeker.getLastLoginAt(),
                seeker.getLastLoginIp());
    }

    @Transactional(readOnly = true)
    public AdminDashboard adminDashboard(Long adminId) {
        List<JobSeeker> candidates = jobSeekerRepository.findAllByAdminIdOrderById(adminId);
        long candidateCount = candidates.size();

        Map<JobField, Long> countsByField = candidates.stream()
                .collect(Collectors.groupingBy(JobSeeker::getField,
                        () -> new EnumMap<>(JobField.class),
                        Collectors.counting()));
        List<FieldStat> fieldDistribution = countsByField.entrySet().stream()
                .map(entry -> new FieldStat(
                        entry.getKey(),
                        entry.getKey().getLabel(),
                        entry.getValue(),
                        candidateCount == 0
                                ? 0
                                : (int) Math.round(entry.getValue() * 100.0 / candidateCount)))
                .sorted(Comparator.comparing(FieldStat::candidateCount).reversed())
                .toList();

        long openPostingCount = jobPostingService.countOpenByCompany(adminId);
        long totalPostingCount = jobPostingService.countByCompany(adminId);
        long applicationCount = jobApplicationService.countByCompany(adminId);
        long pendingApplicationCount = jobApplicationService.countPendingByCompany(adminId);
        long todayLoginCount = auditService.countTodaySeekerLogins();

        List<JobPostingView> recentPostings = jobPostingService.findLatestForAdmin(adminId, 4);
        List<JobApplicationView> recentApplications = jobApplicationService.recentForAdmin(adminId, RECENT_LIMIT);
        List<JobSeekerSummary> recentCandidates = jobSeekerService.findRecentCandidates(adminId, 4);

        return new AdminDashboard(
                candidateCount,
                openPostingCount,
                totalPostingCount,
                applicationCount,
                pendingApplicationCount,
                todayLoginCount,
                fieldDistribution,
                recentPostings,
                recentApplications,
                recentCandidates);
    }
}
