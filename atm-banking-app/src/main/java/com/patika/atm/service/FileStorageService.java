package com.patika.atm.service;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/**
 * File-based persistence (input/output) kept in sync with the database.
 */
public interface FileStorageService {

    void appendCustomerRecord(CustomerFileRecord record);

    void appendTransactionRecord(TransactionFileRecord record);

    List<String> readCustomerRecords();

    List<String> readTransactionRecords();

    void writeCustomersCsv(Writer writer, List<CustomerFileRecord> records) throws IOException;

    void writeTransactionsCsv(Writer writer, List<TransactionFileRecord> records) throws IOException;
}
