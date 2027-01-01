package com.patika.jobfinder.dto;

import java.time.LocalDateTime;
import java.util.List;

public record JobSeekerDashboard(
        Long jobSeekerId,
        String fullName,
        String fieldLabel,
        String cityLabel,
        int experienceYears,
        String educationLabel,
        String militaryLabel,
        String skills,
        long applicationCount,
        long activeApplicationCount,
        long acceptedApplicationCount,
        List<JobApplicationView> recentApplications,
        List<JobPostingView> recommendedJobs,
        LocalDateTime lastLoginAt,
        String lastLoginIp
) {
}
