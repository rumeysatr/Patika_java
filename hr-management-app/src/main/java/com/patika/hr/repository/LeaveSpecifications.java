package com.patika.hr.repository;

import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.LeaveStatus;
import com.patika.hr.domain.enums.LeaveType;

/**
 * Composable JPA Specifications for the leave list filters.
 */
public final class LeaveSpecifications {

    private LeaveSpecifications() {
    }

    public static Specification<LeaveRequest> belongsToAdmin(Long adminId) {
        return (root, query, builder) ->
                builder.equal(root.get("employee").get("admin").get("id"), adminId);
    }

    public static Specification<LeaveRequest> hasStatus(LeaveStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("status"), status);
    }

    public static Specification<LeaveRequest> hasType(LeaveType type) {
        return (root, query, builder) -> type == null
                ? builder.conjunction()
                : builder.equal(root.get("type"), type);
    }

    public static Specification<LeaveRequest> approvedOn(LocalDate date) {
        return (root, query, builder) -> builder.and(
                builder.equal(root.get("status"), LeaveStatus.APPROVED),
                builder.lessThanOrEqualTo(root.get("startDate"), date),
                builder.greaterThanOrEqualTo(root.get("endDate"), date));
    }
}
