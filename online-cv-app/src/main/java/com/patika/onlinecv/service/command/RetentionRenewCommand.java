package com.patika.onlinecv.service.command;

import com.patika.onlinecv.domain.enums.CvRetentionPeriod;

public record RetentionRenewCommand(
        Long userId,
        CvRetentionPeriod retentionPeriod
) {
}
