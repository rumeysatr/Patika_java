package com.patika.onlinecv.dto;

import java.util.List;

public record AdminDashboard(
        long userCount,
        long activeCount,
        long blockedCount,
        long validRetentionCount,
        long expiringRetentionCount,
        long expiredRetentionCount,
        double averageExperience,
        List<FieldStat> fieldDistribution,
        List<CvUserSummary> recentUsers,
        long todayLoginCount,
        List<LoginEventView> recentLogins
) {
}
