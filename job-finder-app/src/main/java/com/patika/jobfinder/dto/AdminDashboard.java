package com.patika.jobfinder.dto;

import java.util.List;

public record AdminDashboard(
        long candidateCount,
        long openPostingCount,
        long totalPostingCount,
        long applicationCount,
        long pendingApplicationCount,
        long todayLoginCount,
        List<FieldStat> fieldDistribution,
        List<JobPostingView> recentPostings,
        List<JobApplicationView> recentApplications,
        List<JobSeekerSummary> recentCandidates
) {
}
