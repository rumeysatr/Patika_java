package com.patika.jobfinder.dto;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Job seeker row used by the company candidate pool and REST API")
public record JobSeekerSummary(
        Long id,
        String fullName,
        String firstName,
        String lastName,
        String username,
        String email,
        String phone,
        City city,
        String cityLabel,
        JobField field,
        String fieldLabel,
        int experienceYears,
        EducationLevel educationLevel,
        String educationLabel,
        MilitaryStatus militaryStatus,
        String militaryLabel,
        String skills,
        AccountStatus accountStatus,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
