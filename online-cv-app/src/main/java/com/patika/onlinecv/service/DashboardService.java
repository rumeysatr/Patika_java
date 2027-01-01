package com.patika.onlinecv.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.RetentionStatus;
import com.patika.onlinecv.dto.AdminDashboard;
import com.patika.onlinecv.dto.AuditView;
import com.patika.onlinecv.dto.CvDashboard;
import com.patika.onlinecv.dto.CvUserSummary;
import com.patika.onlinecv.dto.FieldStat;
import com.patika.onlinecv.dto.LoginEventView;
import com.patika.onlinecv.exception.ResourceNotFoundException;
import com.patika.onlinecv.repository.CvUserRepository;
import com.patika.onlinecv.service.score.CvScoreSummary;

/**
 * Builds dashboard read models for CV users and HR.
 */
@Service
public class DashboardService {

    private static final int RECENT_ACTIVITY_LIMIT = 5;

    private final CvUserRepository cvUserRepository;
    private final CvUserService cvUserService;
    private final CvScoreService cvScoreService;
    private final AuditService auditService;

    public DashboardService(CvUserRepository cvUserRepository,
                            CvUserService cvUserService,
                            CvScoreService cvScoreService,
                            AuditService auditService) {
        this.cvUserRepository = cvUserRepository;
        this.cvUserService = cvUserService;
        this.cvScoreService = cvScoreService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public CvDashboard userDashboard(Long userId) {
        CvUser user = cvUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı: " + userId));
        LocalDate today = LocalDate.now();
        RetentionStatus retention = RetentionStatus.from(user.getCvRetentionUntil(), today);
        long daysLeft = ChronoUnit.DAYS.between(today, user.getCvRetentionUntil());
        CvScoreSummary scores = cvScoreService.evaluate(user);
        List<AuditView> recentActivity = auditService.findRecentActivity(userId, RECENT_ACTIVITY_LIMIT);

        return new CvDashboard(
                user.getId(),
                user.getFullName(),
                user.getHeadline(),
                user.getField().getLabel(),
                user.getCity().getLabel(),
                user.getExperienceYears(),
                user.getEducationLevel().getLabel(),
                user.getMilitaryStatus().getLabel(),
                user.getSkills(),
                scores.strength(),
                scores.completeness(),
                scores.strengthMissingItems(),
                user.getRetentionPeriod(),
                user.getRetentionPeriod().getLabel(),
                user.getCvRetentionUntil(),
                retention,
                retention.getLabel(),
                daysLeft,
                user.isKvkkConsent(),
                user.getConsentAt(),
                user.getLastLoginAt(),
                user.getLastLoginIp(),
                user.getCvUpdatedAt(),
                recentActivity);
    }

    @Transactional(readOnly = true)
    public AdminDashboard adminDashboard(Long adminId) {
        List<CvUser> users = cvUserRepository.findAllByAdminIdOrderById(adminId);
        long userCount = users.size();
        long activeCount = users.stream()
                .filter(user -> user.getAccountStatus() == AccountStatus.ACTIVE)
                .count();
        long blockedCount = userCount - activeCount;

        Map<RetentionStatus, Long> retentionCounts = users.stream()
                .collect(Collectors.groupingBy(
                        user -> RetentionStatus.from(user.getCvRetentionUntil(), LocalDate.now()),
                        () -> new EnumMap<>(RetentionStatus.class),
                        Collectors.counting()));

        double averageExperience = users.stream()
                .mapToInt(CvUser::getExperienceYears)
                .average()
                .orElse(0.0);
        averageExperience = Math.round(averageExperience * 10.0) / 10.0;

        Map<JobField, Long> countsByField = users.stream()
                .collect(Collectors.groupingBy(CvUser::getField,
                        () -> new EnumMap<>(JobField.class),
                        Collectors.counting()));
        List<FieldStat> fieldDistribution = countsByField.entrySet().stream()
                .map(entry -> new FieldStat(
                        entry.getKey(),
                        entry.getKey().getLabel(),
                        entry.getValue(),
                        userCount == 0 ? 0 : (int) Math.round(entry.getValue() * 100.0 / userCount)))
                .sorted(Comparator.comparing(FieldStat::userCount).reversed())
                .toList();

        List<CvUserSummary> recentUsers = cvUserService.findRecentCandidates(adminId, 4);
        long todayLoginCount = auditService.countTodayUserLogins();
        List<LoginEventView> recentLogins = auditService.findTodayUserLogins(4);

        return new AdminDashboard(
                userCount,
                activeCount,
                blockedCount,
                retentionCounts.getOrDefault(RetentionStatus.ACTIVE, 0L),
                retentionCounts.getOrDefault(RetentionStatus.EXPIRING_SOON, 0L),
                retentionCounts.getOrDefault(RetentionStatus.EXPIRED, 0L),
                averageExperience,
                fieldDistribution,
                recentUsers,
                todayLoginCount,
                recentLogins);
    }
}
