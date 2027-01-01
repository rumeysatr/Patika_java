package com.patika.jobfinder.dto;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Full job seeker profile. The password is never returned in clear text or as a hash.")
public record JobSeekerDetail(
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
        String workExperience,
        String about,
        AccountStatus accountStatus,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        String lastLoginIp,
        LocalDateTime createdAt,
        String maskedPassword,
        String adminUsername,
        String companyName,
        long applicationCount,
        long activeApplicationCount,
        long acceptedApplicationCount
) {
}
