package com.patika.jobfinder.dto;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.ApplicationStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Job application row for job seeker and company screens")
public record JobApplicationView(
        Long id,
        String referenceNo,
        Long postingId,
        String postingTitle,
        String companyName,
        String postingFieldLabel,
        String postingCityLabel,
        Long applicantId,
        String applicantName,
        String applicantFieldLabel,
        int applicantExperienceYears,
        String applicantEducationLabel,
        String applicantMilitaryLabel,
        String applicantSkills,
        ApplicationStatus status,
        String statusLabel,
        String coverLetter,
        LocalDateTime createdAt,
        String reviewedByName,
        LocalDateTime reviewedAt,
        LocalDateTime updatedAt,
        Integer matchScore
) {
}
