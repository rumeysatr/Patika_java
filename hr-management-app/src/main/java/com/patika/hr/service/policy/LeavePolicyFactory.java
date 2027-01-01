package com.patika.hr.service.policy;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.ErrorCode;

/**
 * Factory that maps each leave type to its policy bean. Spring injects every policy, so
 * adding a new leave type is enough to register its rules.
 */
@Component
public class LeavePolicyFactory {

    private final Map<LeaveType, LeavePolicy> policies;

    public LeavePolicyFactory(List<LeavePolicy> policyList) {
        this.policies = policyList.stream().collect(Collectors.toMap(
                LeavePolicy::type,
                Function.identity(),
                (first, second) -> {
                    throw new IllegalStateException("Duplicate leave policy for " + first.type());
                },
                () -> new EnumMap<>(LeaveType.class)));

        Arrays.stream(LeaveType.values())
                .filter(type -> !policies.containsKey(type))
                .findFirst()
                .ifPresent(type -> {
                    throw new IllegalStateException("No leave policy registered for " + type);
                });
    }

    public LeavePolicy get(LeaveType type) {
        return Optional.ofNullable(policies.get(type))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_LEAVE,
                        "Desteklenmeyen izin türü: " + type));
    }
}
