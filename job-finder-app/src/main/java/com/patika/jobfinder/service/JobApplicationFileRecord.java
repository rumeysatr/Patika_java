package com.patika.jobfinder.service;

import java.time.LocalDateTime;

import com.patika.jobfinder.domain.enums.ApplicationStatus;

/**
 * CSV row for a job application activity.
 */
public record JobApplicationFileRecord(
        LocalDateTime occurredAt,
        String referenceNo,
        String postingTitle,
        String applicantUsername,
        ApplicationStatus status,
        String coverLetter
) {
}
