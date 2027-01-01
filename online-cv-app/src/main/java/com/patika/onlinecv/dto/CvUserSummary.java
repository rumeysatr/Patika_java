package com.patika.onlinecv.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "CV user row used by the HR CV pool and REST API")
public record CvUserSummary(
        Long id,
        String fullName,
        String username,
        String email,
        String phone,
        String headline,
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
        CvRetentionPeriod retentionPeriod,
        String retentionPeriodLabel,
        LocalDate cvRetentionUntil,
        RetentionStatus retentionStatus,
        String retentionLabel,
        LocalDateTime createdAt
) {
}
