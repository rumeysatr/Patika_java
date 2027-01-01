package com.patika.hr.service.policy;

import org.springframework.stereotype.Component;

import com.patika.hr.domain.enums.LeaveType;

@Component
public class UnpaidLeavePolicy extends AbstractLeavePolicy {

    public UnpaidLeavePolicy() {
        super(LeaveType.UNPAID);
    }

    @Override
    protected int maxWorkingDays() {
        return 60;
    }

    @Override
    protected boolean requiresReason() {
        return true;
    }
}
