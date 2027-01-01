package com.patika.hr.service.policy;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;

@Component
public class ParentalLeavePolicy extends AbstractLeavePolicy {

    public ParentalLeavePolicy() {
        super(LeaveType.PARENTAL);
    }

    @Override
    protected int maxWorkingDays() {
        return 120;
    }

    @Override
    protected boolean requiresReason() {
        return false;
    }
}
