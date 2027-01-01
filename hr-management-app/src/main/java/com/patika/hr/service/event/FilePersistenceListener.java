package com.patika.hr.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.patika.hr.service.EmployeeFileRecord;
import com.patika.hr.service.FileStorageService;
import com.patika.hr.service.LeaveFileRecord;

/**
 * Observer of domain events. After the database transaction commits, the employee or leave
 * activity is appended to the CSV files. File IO therefore never affects the DB commit.
 */
@Component
public class FilePersistenceListener {

    private static final Logger log = LoggerFactory.getLogger(FilePersistenceListener.class);

    private final FileStorageService fileStorageService;

    public FilePersistenceListener(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEmployeeRegistered(EmployeeRegisteredEvent event) {
        fileStorageService.appendEmployeeRecord(new EmployeeFileRecord(
                event.registeredAt(),
                event.employeeId(),
                event.username(),
                event.fullName(),
                event.email(),
                event.department(),
                event.position(),
                event.employmentType(),
                event.salary(),
                event.hireDate(),
                event.accountStatus()));
        log.debug("Employee written to CSV after commit: id={}", event.employeeId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onLeaveChanged(LeaveChangedEvent event) {
        fileStorageService.appendLeaveRecord(new LeaveFileRecord(
                event.occurredAt(),
                event.referenceNo(),
                event.employeeUsername(),
                event.type(),
                event.startDate(),
                event.endDate(),
                event.days(),
                event.status(),
                event.reason()));
        log.debug("Leave activity written to CSV after commit: ref={}, status={}",
                event.referenceNo(), event.status());
    }
}
