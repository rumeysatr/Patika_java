package com.patika.jobfinder.service.command;

import java.math.BigDecimal;

import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;

public record JobPostingCommand(
        Long postingId,
        String title,
        JobField field,
        City city,
        EmploymentType employmentType,
        int minExperienceYears,
        EducationLevel requiredEducation,
        boolean militaryRequired,
        String skills,
        String description,
        BigDecimal salaryMin,
        BigDecimal salaryMax
) {
}
