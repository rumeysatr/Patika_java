package com.patika.onlinecv.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.patika.onlinecv.service.CvUserFileRecord;
import com.patika.onlinecv.service.FileStorageService;

/**
 * Observer of domain events. After the database transaction commits, the new CV user is
 * appended to the CSV file. File IO never affects the DB commit.
 */
@Component
public class FilePersistenceListener {

    private static final Logger log = LoggerFactory.getLogger(FilePersistenceListener.class);

    private final FileStorageService fileStorageService;

    public FilePersistenceListener(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCvUserRegistered(CvUserRegisteredEvent event) {
        fileStorageService.appendCvUserRecord(new CvUserFileRecord(
                event.registeredAt(),
                event.userId(),
                event.username(),
                event.firstName(),
                event.lastName(),
                event.email(),
                event.phone(),
                event.city(),
                event.field(),
                event.headline(),
                event.experienceYears(),
                event.educationLevel(),
                event.schoolName(),
                event.militaryStatus(),
                event.retentionPeriod(),
                event.cvRetentionUntil(),
                event.kvkkConsent(),
                event.accountStatus()));
        log.debug("CV user written to CSV after commit: id={}", event.userId());
    }
}
