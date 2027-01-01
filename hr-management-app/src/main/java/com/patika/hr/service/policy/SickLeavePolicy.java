package com.patika.hr.service.policy;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;

@Component
public class SickLeavePolicy extends AbstractLeavePolicy {

    public SickLeavePolicy() {
        super(LeaveType.SICK);
    }

    @Override
    protected int maxWorkingDays() {
        return 10;
    }

    @Override
    protected boolean requiresReason() {
        return true;
    }
}
