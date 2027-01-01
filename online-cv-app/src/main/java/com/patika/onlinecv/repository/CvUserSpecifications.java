package com.patika.onlinecv.repository;

import java.time.LocalDate;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.patika.onlinecv.domain.CvUser;
import com.patika.onlinecv.domain.enums.AccountStatus;
import com.patika.onlinecv.domain.enums.City;
import com.patika.onlinecv.domain.enums.EducationLevel;
import com.patika.onlinecv.domain.enums.JobField;
import com.patika.onlinecv.domain.enums.MilitaryStatus;
import com.patika.onlinecv.domain.enums.RetentionStatus;

/**
 * Composable JPA Specifications for the HR CV pool filters, including KVKK retention state.
 */
public final class CvUserSpecifications {

    private static final int EXPIRING_DAYS = 30;

    private CvUserSpecifications() {
    }

    public static Specification<CvUser> belongsToAdmin(Long adminId) {
        return (root, query, builder) -> builder.equal(root.get("admin").get("id"), adminId);
    }

    public static Specification<CvUser> matches(String text) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(text)) {
                return builder.conjunction();
            }
            String pattern = "%" + text.trim().toLowerCase(Locale.ROOT) + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("firstName")), pattern),
                    builder.like(builder.lower(root.get("lastName")), pattern),
                    builder.like(builder.lower(root.get("username")), pattern),
                    builder.like(builder.lower(root.get("email")), pattern),
                    builder.like(builder.lower(root.get("headline")), pattern),
                    builder.like(builder.lower(root.get("skills")), pattern),
                    builder.like(builder.lower(root.get("workExperience")), pattern),
                    builder.like(builder.lower(root.get("schoolName")), pattern));
        };
    }

    public static Specification<CvUser> hasField(JobField field) {
        return (root, query, builder) -> field == null
                ? builder.conjunction()
                : builder.equal(root.get("field"), field);
    }

    public static Specification<CvUser> hasCity(City city) {
        return (root, query, builder) -> city == null
                ? builder.conjunction()
                : builder.equal(root.get("city"), city);
    }

    public static Specification<CvUser> hasEducation(EducationLevel educationLevel) {
        return (root, query, builder) -> educationLevel == null
                ? builder.conjunction()
                : builder.equal(root.get("educationLevel"), educationLevel);
    }

    public static Specification<CvUser> hasMilitaryStatus(MilitaryStatus militaryStatus) {
        return (root, query, builder) -> militaryStatus == null
                ? builder.conjunction()
                : builder.equal(root.get("militaryStatus"), militaryStatus);
    }

    public static Specification<CvUser> hasStatus(AccountStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("accountStatus"), status);
    }

    public static Specification<CvUser> minExperience(Integer minExperience) {
        return (root, query, builder) -> minExperience == null
                ? builder.conjunction()
                : builder.greaterThanOrEqualTo(root.get("experienceYears"), minExperience);
    }

    public static Specification<CvUser> hasRetentionStatus(RetentionStatus status) {
        return (root, query, builder) -> {
            if (status == null) {
                return builder.conjunction();
            }
            LocalDate today = LocalDate.now();
            LocalDate expiringLimit = today.plusDays(EXPIRING_DAYS);
            return switch (status) {
                case ACTIVE -> builder.greaterThan(root.get("cvRetentionUntil"), expiringLimit);
                case EXPIRING_SOON -> builder.and(
                        builder.greaterThanOrEqualTo(root.get("cvRetentionUntil"), today),
                        builder.lessThanOrEqualTo(root.get("cvRetentionUntil"), expiringLimit));
                case EXPIRED -> builder.lessThan(root.get("cvRetentionUntil"), today);
            };
        };
    }
}
