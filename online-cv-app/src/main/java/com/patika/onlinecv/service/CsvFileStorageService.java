package com.patika.onlinecv.service;

import java.io.IOException;
import java.io.UncheckedIOException;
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
 * CSV implementation of {@link FileStorageService}. Registrations and seed data are appended to
 * {@code data/cv-users.csv} in addition to the database. No password material is ever written.
 */
@Service
public class CsvFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CsvFileStorageService.class);

    public static final String CV_USER_HEADER =
            "created_at,id,username,first_name,last_name,email,phone,city,field,headline,"
                    + "experience_years,education_level,school_name,military_status,"
                    + "retention_period,cv_retention_until,kvkk_consent,status";

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path dataDirectory;
    private final Path cvUserFile;

    public CsvFileStorageService(@Value("${app.storage.data-dir:data}") String dataDirectory) {
        this.dataDirectory = Paths.get(dataDirectory).toAbsolutePath().normalize();
        this.cvUserFile = this.dataDirectory.resolve("cv-users.csv");
        try {
            Files.createDirectories(this.dataDirectory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create data directory: " + this.dataDirectory, ex);
        }
    }

    @Override
    public synchronized void appendCvUserRecord(CvUserFileRecord record) {
        try {
            boolean needsHeader = !Files.exists(cvUserFile) || Files.size(cvUserFile) == 0;
            String payload = (needsHeader ? CV_USER_HEADER + System.lineSeparator() : "") + line(record)
                    + System.lineSeparator();
            Files.writeString(cvUserFile, payload, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.debug("Appended CV user record to {}", cvUserFile.getFileName());
        } catch (IOException ex) {
            log.error("Could not append CV user record to {}: {}", cvUserFile, ex.getMessage());
        }
    }

    @Override
    public List<String> readCvUserRecords() {
        try {
            if (!Files.exists(cvUserFile)) {
                return List.of();
            }
            return Files.readAllLines(cvUserFile, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.error("Could not read {}: {}", cvUserFile, ex.getMessage());
            return List.of();
        }
    }

    private String line(CvUserFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.createdAt())),
                escape(record.id() == null ? "" : record.id().toString()),
                escape(record.username()),
                escape(record.firstName()),
                escape(record.lastName()),
                escape(record.email()),
                escape(record.phone()),
                escape(record.city() == null ? "" : record.city().name()),
                escape(record.field() == null ? "" : record.field().name()),
                escape(record.headline()),
                escape(String.valueOf(record.experienceYears())),
                escape(record.educationLevel() == null ? "" : record.educationLevel().name()),
                escape(record.schoolName()),
                escape(record.militaryStatus() == null ? "" : record.militaryStatus().name()),
                escape(record.retentionPeriod() == null ? "" : record.retentionPeriod().name()),
                escape(formatDate(record.cvRetentionUntil())),
                escape(String.valueOf(record.kvkkConsent())),
                escape(record.accountStatus() == null ? "" : record.accountStatus().name()));
    }

    private String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMAT.format(value);
    }

    private String formatDate(LocalDate value) {
        return value == null ? "" : DateTimeFormatter.ISO_LOCAL_DATE.format(value);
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
