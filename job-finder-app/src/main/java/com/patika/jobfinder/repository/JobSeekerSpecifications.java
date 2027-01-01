package com.patika.jobfinder.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.AccountStatus;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.MilitaryStatus;

/**
 * Composable JPA Specifications for the company candidate pool filters.
 */
public final class JobSeekerSpecifications {

    private JobSeekerSpecifications() {
    }

    public static Specification<JobSeeker> belongsToAdmin(Long adminId) {
        return (root, query, builder) -> builder.equal(root.get("admin").get("id"), adminId);
    }

    public static Specification<JobSeeker> matches(String text) {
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
                    builder.like(builder.lower(root.get("skills")), pattern),
                    builder.like(builder.lower(root.get("workExperience")), pattern));
        };
    }

    public static Specification<JobSeeker> hasField(JobField field) {
        return (root, query, builder) -> field == null
                ? builder.conjunction()
                : builder.equal(root.get("field"), field);
    }

    public static Specification<JobSeeker> hasCity(City city) {
        return (root, query, builder) -> city == null
                ? builder.conjunction()
                : builder.equal(root.get("city"), city);
    }

    public static Specification<JobSeeker> hasEducation(EducationLevel educationLevel) {
        return (root, query, builder) -> educationLevel == null
                ? builder.conjunction()
                : builder.equal(root.get("educationLevel"), educationLevel);
    }

    public static Specification<JobSeeker> hasMilitaryStatus(MilitaryStatus militaryStatus) {
        return (root, query, builder) -> militaryStatus == null
                ? builder.conjunction()
                : builder.equal(root.get("militaryStatus"), militaryStatus);
    }

    public static Specification<JobSeeker> hasStatus(AccountStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("accountStatus"), status);
    }

    public static Specification<JobSeeker> minExperience(Integer minExperience) {
        return (root, query, builder) -> minExperience == null
                ? builder.conjunction()
                : builder.greaterThanOrEqualTo(root.get("experienceYears"), minExperience);
    }
}
