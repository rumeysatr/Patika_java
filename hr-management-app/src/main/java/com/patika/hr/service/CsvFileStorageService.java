package com.patika.hr.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * CSV implementation of {@link FileStorageService}. Registrations, leave activity and seed
 * data are appended to {@code data/employees.csv} and {@code data/leaves.csv} in addition to
 * being saved in the database. No password material is ever written.
 */
@Service
public class CsvFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CsvFileStorageService.class);

    public static final String EMPLOYEE_HEADER =
            "created_at,id,username,full_name,email,department,position,employment_type,"
                    + "salary,hire_date,status";
    public static final String LEAVE_HEADER =
            "occurred_at,reference_no,employee_username,leave_type,start_date,end_date,days,status,reason";

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final Path dataDirectory;
    private final Path employeeFile;
    private final Path leaveFile;

    public CsvFileStorageService(@Value("${app.storage.data-dir:data}") String dataDirectory) {
        this.dataDirectory = Paths.get(dataDirectory).toAbsolutePath().normalize();
        this.employeeFile = this.dataDirectory.resolve("employees.csv");
        this.leaveFile = this.dataDirectory.resolve("leaves.csv");
        try {
            Files.createDirectories(this.dataDirectory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create data directory: " + this.dataDirectory, ex);
        }
    }

    @Override
    public synchronized void appendEmployeeRecord(EmployeeFileRecord record) {
        append(employeeFile, EMPLOYEE_HEADER, employeeLine(record));
    }

    @Override
    public synchronized void appendLeaveRecord(LeaveFileRecord record) {
        append(leaveFile, LEAVE_HEADER, leaveLine(record));
    }

    @Override
    public List<String> readEmployeeRecords() {
        return readLines(employeeFile);
    }

    @Override
    public List<String> readLeaveRecords() {
        return readLines(leaveFile);
    }

    private void append(Path file, String header, String line) {
        try {
            boolean needsHeader = !Files.exists(file) || Files.size(file) == 0;
            String payload = (needsHeader ? header + System.lineSeparator() : "") + line + System.lineSeparator();
            Files.writeString(file, payload, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.debug("Appended record to {}", file.getFileName());
        } catch (IOException ex) {
            log.error("Could not append record to {}: {}", file, ex.getMessage());
        }
    }

    private List<String> readLines(Path file) {
        try {
            if (!Files.exists(file)) {
                return List.of();
            }
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.error("Could not read {}: {}", file, ex.getMessage());
            return List.of();
        }
    }

    private String employeeLine(EmployeeFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.createdAt())),
                escape(record.id() == null ? "" : record.id().toString()),
                escape(record.username()),
                escape(record.fullName()),
                escape(record.email()),
                escape(record.department() == null ? "" : record.department().name()),
                escape(record.position()),
                escape(record.employmentType() == null ? "" : record.employmentType().name()),
                escape(formatMoney(record.salary())),
                escape(formatDate(record.hireDate())),
                escape(record.accountStatus() == null ? "" : record.accountStatus().name()));
    }

    private String leaveLine(LeaveFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.occurredAt())),
                escape(record.referenceNo()),
                escape(record.employeeUsername()),
                escape(record.type() == null ? "" : record.type().name()),
                escape(formatDate(record.startDate())),
                escape(formatDate(record.endDate())),
                escape(String.valueOf(record.days())),
                escape(record.status() == null ? "" : record.status().name()),
                escape(record.reason()));
    }

    private String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMAT.format(value);
    }

    private String formatDate(LocalDate value) {
        return value == null ? "" : DATE_FORMAT.format(value);
    }

    private String formatMoney(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
