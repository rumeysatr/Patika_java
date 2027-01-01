package com.patika.jobfinder.repository;

import org.springframework.data.jpa.domain.Specification;

import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.enums.ApplicationStatus;

/**
 * Composable JPA Specifications for application lists.
 */
public final class JobApplicationSpecifications {

    private JobApplicationSpecifications() {
    }

    public static Specification<JobApplication> belongsToCompany(Long companyId) {
        return (root, query, builder) ->
                builder.equal(root.get("posting").get("company").get("id"), companyId);
    }

    public static Specification<JobApplication> forApplicant(Long applicantId) {
        return (root, query, builder) ->
                builder.equal(root.get("applicant").get("id"), applicantId);
    }

    public static Specification<JobApplication> hasStatus(ApplicationStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("status"), status);
    }

    public static Specification<JobApplication> forPosting(Long postingId) {
        return (root, query, builder) -> postingId == null
                ? builder.conjunction()
                : builder.equal(root.get("posting").get("id"), postingId);
    }
}
