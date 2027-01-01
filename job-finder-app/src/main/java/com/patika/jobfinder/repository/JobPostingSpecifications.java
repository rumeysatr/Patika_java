package com.patika.jobfinder.repository;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.JobSeeker;
import com.patika.jobfinder.domain.enums.City;
import com.patika.jobfinder.domain.enums.EducationLevel;
import com.patika.jobfinder.domain.enums.EmploymentType;
import com.patika.jobfinder.domain.enums.JobField;
import com.patika.jobfinder.domain.enums.PostingStatus;

/**
 * Composable JPA Specifications for company posting lists and the job seeker job board.
 */
public final class JobPostingSpecifications {

    private JobPostingSpecifications() {
    }

    public static Specification<JobPosting> belongsToCompany(Long companyId) {
        return (root, query, builder) -> builder.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<JobPosting> hasStatus(PostingStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("status"), status);
    }

    public static Specification<JobPosting> isOpen() {
        return (root, query, builder) -> builder.equal(root.get("status"), PostingStatus.OPEN);
    }

    public static Specification<JobPosting> matches(String text) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(text)) {
                return builder.conjunction();
            }
            String pattern = "%" + text.trim().toLowerCase(Locale.ROOT) + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("title")), pattern),
                    builder.like(builder.lower(root.get("skills")), pattern),
                    builder.like(builder.lower(root.get("description")), pattern));
        };
    }

    public static Specification<JobPosting> hasField(JobField field) {
        return (root, query, builder) -> field == null
                ? builder.conjunction()
                : builder.equal(root.get("field"), field);
    }

    public static Specification<JobPosting> hasCity(City city) {
        return (root, query, builder) -> city == null
                ? builder.conjunction()
                : builder.equal(root.get("city"), city);
    }

    public static Specification<JobPosting> hasEmploymentType(EmploymentType employmentType) {
        return (root, query, builder) -> employmentType == null
                ? builder.conjunction()
                : builder.equal(root.get("employmentType"), employmentType);
    }

    public static Specification<JobPosting> maxRequiredExperience(Integer maxExperience) {
        return (root, query, builder) -> maxExperience == null
                ? builder.conjunction()
                : builder.lessThanOrEqualTo(root.get("minExperienceYears"), maxExperience);
    }

    /**
     * Postings the given job seeker is eligible for: open status, same field, enough experience,
     * sufficient education and military requirement satisfied (or not required).
     */
    public static Specification<JobPosting> suitableFor(JobSeeker seeker) {
        return (root, query, builder) -> {
            List<EducationLevel> acceptableLevels = Arrays.stream(EducationLevel.values())
                    .filter(level -> seeker.getEducationLevel().isAtLeast(level))
                    .toList();
            var predicate = builder.and(
                    builder.equal(root.get("status"), PostingStatus.OPEN),
                    builder.equal(root.get("field"), seeker.getField()),
                    builder.equal(root.get("city"), seeker.getCity()),
                    builder.lessThanOrEqualTo(root.get("minExperienceYears"), seeker.getExperienceYears()),
                    root.get("requiredEducation").in(acceptableLevels));
            if (!seeker.getMilitaryStatus().satisfiesRequirement()) {
                predicate = builder.and(predicate, builder.isFalse(root.get("militaryRequired")));
            }
            return predicate;
        };
    }
}
