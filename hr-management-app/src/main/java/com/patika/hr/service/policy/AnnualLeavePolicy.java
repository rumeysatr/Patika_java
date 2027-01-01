package com.patika.hr.service.policy;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;

@Component
public class AnnualLeavePolicy extends AbstractLeavePolicy {

    public AnnualLeavePolicy() {
        super(LeaveType.ANNUAL);
    }

    @Override
    protected int maxWorkingDays() {
        return 30;
    }

    @Override
    protected boolean requiresReason() {
        return false;
    }
}
