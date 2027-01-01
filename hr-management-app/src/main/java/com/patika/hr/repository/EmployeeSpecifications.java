package com.patika.hr.repository;

import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Department;

/**
 * Composable JPA Specifications for the employee list filters.
 */
public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> belongsToAdmin(Long adminId) {
        return (root, query, builder) -> builder.equal(root.get("admin").get("id"), adminId);
    }

    public static Specification<Employee> matches(String text) {
        return (root, query, builder) -> {
            if (!StringUtils.hasText(text)) {
                return builder.conjunction();
            }
            String pattern = "%" + text.trim().toLowerCase(Locale.ROOT) + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("fullName")), pattern),
                    builder.like(builder.lower(root.get("username")), pattern),
                    builder.like(builder.lower(root.get("email")), pattern),
                    builder.like(builder.lower(root.get("position")), pattern));
        };
    }

    public static Specification<Employee> hasDepartment(Department department) {
        return (root, query, builder) -> department == null
                ? builder.conjunction()
                : builder.equal(root.get("department"), department);
    }

    public static Specification<Employee> hasStatus(AccountStatus status) {
        return (root, query, builder) -> status == null
                ? builder.conjunction()
                : builder.equal(root.get("accountStatus"), status);
    }
}
