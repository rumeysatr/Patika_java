package com.patika.jobfinder.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.patika.jobfinder.service.FileStorageService;
import com.patika.jobfinder.service.JobApplicationFileRecord;
import com.patika.jobfinder.service.JobPostingFileRecord;
import com.patika.jobfinder.service.JobSeekerFileRecord;

/**
 * Observer of domain events. After the database transaction commits, the seeker, posting or
 * application activity is appended to the CSV files. File IO never affects the DB commit.
 */
@Component
public class FilePersistenceListener {

    private static final Logger log = LoggerFactory.getLogger(FilePersistenceListener.class);

    private final FileStorageService fileStorageService;

    public FilePersistenceListener(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onJobSeekerRegistered(JobSeekerRegisteredEvent event) {
        fileStorageService.appendJobSeekerRecord(new JobSeekerFileRecord(
                event.registeredAt(),
                event.jobSeekerId(),
                event.username(),
                event.firstName(),
                event.lastName(),
                event.email(),
                event.phone(),
                event.city(),
                event.field(),
                event.experienceYears(),
                event.educationLevel(),
                event.militaryStatus(),
                event.accountStatus()));
        log.debug("Job seeker written to CSV after commit: id={}", event.jobSeekerId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onJobPostingChanged(JobPostingChangedEvent event) {
        fileStorageService.appendJobPostingRecord(new JobPostingFileRecord(
                event.occurredAt(),
                event.postingId(),
                event.title(),
                event.companyName(),
                event.field(),
                event.city(),
                event.employmentType(),
                event.minExperienceYears(),
                event.requiredEducation(),
                event.militaryRequired(),
                event.status(),
                event.salaryMin(),
                event.salaryMax()));
        log.debug("Job posting activity written to CSV after commit: id={}, status={}",
                event.postingId(), event.status());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onApplicationChanged(ApplicationChangedEvent event) {
        fileStorageService.appendApplicationRecord(new JobApplicationFileRecord(
                event.occurredAt(),
                event.referenceNo(),
                event.postingTitle(),
                event.applicantUsername(),
                event.status(),
                event.coverLetter()));
        log.debug("Application activity written to CSV after commit: ref={}, status={}",
                event.referenceNo(), event.status());
    }
}
