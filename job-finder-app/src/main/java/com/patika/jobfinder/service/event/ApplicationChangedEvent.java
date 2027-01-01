package com.patika.jobfinder.service.event;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.ApplicationStatus;

public record ApplicationChangedEvent(
        LocalDateTime occurredAt,
        String referenceNo,
        String postingTitle,
        String applicantUsername,
        ApplicationStatus status,
        String coverLetter
) {
}
