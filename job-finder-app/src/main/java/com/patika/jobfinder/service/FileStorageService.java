package com.patika.jobfinder.service;

import java.util.List;

/**
 * File-based persistence (input/output) kept in sync with the database.
 */
public interface FileStorageService {

    void appendJobSeekerRecord(JobSeekerFileRecord record);

    void appendJobPostingRecord(JobPostingFileRecord record);

    void appendApplicationRecord(JobApplicationFileRecord record);

    List<String> readJobSeekerRecords();

    List<String> readJobPostingRecords();

    List<String> readApplicationRecords();
}
