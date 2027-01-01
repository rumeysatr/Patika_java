package com.patika.jobfinder.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Job posting with optional match information for a specific job seeker")
public record JobPostingView(
        Long id,
        String title,
        Long companyId,
        String companyName,
        JobField field,
        String fieldLabel,
        City city,
        String cityLabel,
        EmploymentType employmentType,
        String employmentTypeLabel,
        int minExperienceYears,
        EducationLevel requiredEducation,
        String educationLabel,
        boolean militaryRequired,
        String skills,
        String description,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        PostingStatus status,
        String statusLabel,
        LocalDateTime createdAt,
        long applicationCount,
        Integer matchScore,
        Boolean suitable,
        List<String> matchedRequirements,
        List<String> missingRequirements
) {
}
