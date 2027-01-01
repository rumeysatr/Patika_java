package com.patika.hr.service.policy;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;

@Component
public class OtherLeavePolicy extends AbstractLeavePolicy {

    public OtherLeavePolicy() {
        super(LeaveType.OTHER);
    }

    @Override
    protected int maxWorkingDays() {
        return 15;
    }

    @Override
    protected boolean requiresReason() {
        return true;
    }
}
