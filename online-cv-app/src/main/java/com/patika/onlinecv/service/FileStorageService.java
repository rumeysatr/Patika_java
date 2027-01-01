package com.patika.onlinecv.service;

import java.util.List;

/**
 * File-based persistence (input/output) kept in sync with the database.
 */
public interface FileStorageService {

    void appendCvUserRecord(CvUserFileRecord record);

    List<String> readCvUserRecords();
}
