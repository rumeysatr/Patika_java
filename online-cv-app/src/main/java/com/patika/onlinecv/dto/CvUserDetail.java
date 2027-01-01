package com.patika.onlinecv.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Full CV profile. The password is never returned in clear text or as a hash.")
public record CvUserDetail(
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
        String headline,
        int experienceYears,
        EducationLevel educationLevel,
        String educationLabel,
        String schoolName,
        String departmentName,
        Integer graduationYear,
        MilitaryStatus militaryStatus,
        String militaryLabel,
        String skills,
        String languages,
        String certificates,
        String workExperience,
        String summary,
        AccountStatus accountStatus,
        String statusLabel,
        int failedLoginAttempts,
        LocalDateTime lastLoginAt,
        String lastLoginIp,
        LocalDateTime createdAt,
        LocalDateTime cvUpdatedAt,
        String maskedPassword,
        String adminUsername,
        String companyName,
        boolean kvkkConsent,
        LocalDateTime consentAt,
        CvRetentionPeriod retentionPeriod,
        String retentionPeriodLabel,
        LocalDate cvRetentionUntil,
        RetentionStatus retentionStatus,
        String retentionLabel,
        long retentionDaysLeft,
        int strengthScore,
        int completenessScore,
        List<String> missingCvItems
) {
}
