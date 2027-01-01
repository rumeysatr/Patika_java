package com.patika.jobfinder.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;

/**
 * CSV row for a job posting.
 */
public record JobPostingFileRecord(
        LocalDateTime createdAt,
        Long id,
        String title,
        String companyName,
        JobField field,
        City city,
        EmploymentType employmentType,
        int minExperienceYears,
        EducationLevel requiredEducation,
        boolean militaryRequired,
        PostingStatus status,
        BigDecimal salaryMin,
        BigDecimal salaryMax
) {
}
