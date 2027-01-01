package com.patika.onlinecv.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.patika.onlinecv.domain.enums.CvRetentionPeriod;
import com.patika.onlinecv.domain.enums.RetentionStatus;

public record CvDashboard(
        Long userId,
        String fullName,
        String headline,
        String fieldLabel,
        String cityLabel,
        int experienceYears,
        String educationLabel,
        String militaryLabel,
        String skills,
        int strengthScore,
        int completenessScore,
        List<String> missingCvItems,
        CvRetentionPeriod retentionPeriod,
        String retentionPeriodLabel,
        LocalDate cvRetentionUntil,
        RetentionStatus retentionStatus,
        String retentionLabel,
        long retentionDaysLeft,
        boolean kvkkConsent,
        LocalDateTime consentAt,
        LocalDateTime lastLoginAt,
        String lastLoginIp,
        LocalDateTime cvUpdatedAt,
        List<AuditView> recentActivity
) {
}
