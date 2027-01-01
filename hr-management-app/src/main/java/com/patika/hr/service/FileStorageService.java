package com.patika.hr.service;

import java.util.List;

/**
 * File-based persistence (input/output) kept in sync with the database.
 */
public interface FileStorageService {

    void appendEmployeeRecord(EmployeeFileRecord record);

    void appendLeaveRecord(LeaveFileRecord record);

    List<String> readEmployeeRecords();

    List<String> readLeaveRecords();
}
