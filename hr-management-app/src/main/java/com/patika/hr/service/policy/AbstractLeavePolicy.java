package com.patika.hr.service.policy;

import org.springframework.util.StringUtils;

import com.patika.hr.domain.enums.LeaveType;
import com.patika.hr.exception.BusinessException;
import com.patika.hr.exception.ErrorCode;

/**
 * Template Method shared by all leave policies: common range/reason checks first,
 * then type specific rules.
 */
public abstract class AbstractLeavePolicy implements LeavePolicy {

    private final LeaveType type;

    protected AbstractLeavePolicy(LeaveType type) {
        this.type = type;
    }

    @Override
    public final void validate(LeaveValidationContext context) {
        if (context.workingDays() < 1) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE,
                    "Seçilen tarih aralığında iş günü bulunmuyor.");
        }
        if (context.workingDays() > maxWorkingDays()) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE,
                    type.getLabel() + " en fazla " + maxWorkingDays() + " iş günü olabilir.");
        }
        if (requiresReason() && !StringUtils.hasText(context.reason())) {
            throw new BusinessException(ErrorCode.INVALID_LEAVE,
                    type.getLabel() + " için açıklama zorunludur.");
        }
        validateTypeSpecific(context);
    }

    @Override
    public LeaveType type() {
        return type;
    }

    protected abstract int maxWorkingDays();

    protected abstract boolean requiresReason();

    protected void validateTypeSpecific(LeaveValidationContext context) {
        // Alt sınıflar türe özel ek kural eklemek isterse override eder.
    }
}
