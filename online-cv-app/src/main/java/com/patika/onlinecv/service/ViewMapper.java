package com.patika.onlinecv.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import com.patika.onlinecv.domain.Admin;
import com.patika.onlinecv.domain.AuditEvent;
import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.dto.AuditView;
import com.patika.onlinecv.dto.CvUserDetail;
import com.patika.onlinecv.dto.CvUserSummary;
import com.patika.onlinecv.dto.LoginEventView;
import com.patika.onlinecv.service.score.CvScoreSummary;

/**
 * Maps entities to read models. Must be called inside an active transaction when lazy
 * associations are accessed.
 */
@Component
public class ViewMapper {

    public static final String MASKED_PASSWORD = "••••••••";

    public CvUserSummary toUserSummary(CvUser user) {
        RetentionStatus retention = RetentionStatus.from(user.getCvRetentionUntil(), LocalDate.now());
        return new CvUserSummary(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getHeadline(),
                user.getCity(),
                user.getCity().getLabel(),
                user.getField(),
                user.getField().getLabel(),
                user.getExperienceYears(),
                user.getEducationLevel(),
                user.getEducationLevel().getLabel(),
                user.getMilitaryStatus(),
                user.getMilitaryStatus().getLabel(),
                user.getSkills(),
                user.getAccountStatus(),
                user.getAccountStatus().getLabel(),
                user.getRetentionPeriod(),
                user.getRetentionPeriod().getLabel(),
                user.getCvRetentionUntil(),
                retention,
                retention.getLabel(),
                user.getCreatedAt());
    }

    public CvUserDetail toUserDetail(CvUser user, CvScoreSummary scores) {
        Admin admin = user.getAdmin();
        LocalDate today = LocalDate.now();
        RetentionStatus retention = RetentionStatus.from(user.getCvRetentionUntil(), today);
        long daysLeft = ChronoUnit.DAYS.between(today, user.getCvRetentionUntil());
        return new CvUserDetail(
                user.getId(),
                user.getFullName(),
                user.getFirstName(),
                user.getLastName(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                user.getCity().getLabel(),
                user.getField(),
                user.getField().getLabel(),
                user.getHeadline(),
                user.getExperienceYears(),
                user.getEducationLevel(),
                user.getEducationLevel().getLabel(),
                user.getSchoolName(),
                user.getDepartmentName(),
                user.getGraduationYear(),
                user.getMilitaryStatus(),
                user.getMilitaryStatus().getLabel(),
                user.getSkills(),
                user.getLanguages(),
                user.getCertificates(),
                user.getWorkExperience(),
                user.getSummary(),
                user.getAccountStatus(),
                user.getAccountStatus().getLabel(),
                user.getFailedLoginAttempts(),
                user.getLastLoginAt(),
                user.getLastLoginIp(),
                user.getCreatedAt(),
                user.getCvUpdatedAt(),
                MASKED_PASSWORD,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getCompanyName() : null,
                user.isKvkkConsent(),
                user.getConsentAt(),
                user.getRetentionPeriod(),
                user.getRetentionPeriod().getLabel(),
                user.getCvRetentionUntil(),
                retention,
                retention.getLabel(),
                daysLeft,
                scores.strength(),
                scores.completeness(),
                scores.strengthMissingItems());
    }

    public AuditView toAuditView(AuditEvent event) {
        CvUser user = event.getCvUser();
        return new AuditView(
                event.getId(),
                event.getType(),
                event.getType().getLabel(),
                event.getActorUsername(),
                user != null ? user.getId() : null,
                user != null ? user.getFullName() : null,
                event.getMessage(),
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public LoginEventView toLoginEventView(AuditEvent event) {
        CvUser user = event.getCvUser();
        return new LoginEventView(
                event.getId(),
                user != null ? user.getId() : null,
                event.getActorUsername(),
                user != null ? user.getFullName() : null,
                user != null ? user.getEmail() : null,
                event.getIpAddress(),
                event.getCreatedAt());
    }

    public CvUserFileRecord toFileRecord(CvUser user) {
        return new CvUserFileRecord(
                user.getCreatedAt(),
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                user.getField(),
                user.getHeadline(),
                user.getExperienceYears(),
                user.getEducationLevel(),
                user.getSchoolName(),
                user.getMilitaryStatus(),
                user.getRetentionPeriod(),
                user.getCvRetentionUntil(),
                user.isKvkkConsent(),
                user.getAccountStatus());
    }
}
