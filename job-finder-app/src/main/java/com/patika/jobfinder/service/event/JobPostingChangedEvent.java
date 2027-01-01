package com.patika.jobfinder.service.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;

public record JobPostingChangedEvent(
        LocalDateTime occurredAt,
        Long postingId,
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
