package com.patika.hr.service.policy;

import com.patika.hr.domain.enums.LeaveType;

/**
 * Strategy interface for leave type specific validation rules.
 */
public interface LeavePolicy {

    LeaveType type();

    void validate(LeaveValidationContext context);
}
