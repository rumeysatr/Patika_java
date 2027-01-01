package com.patika.jobfinder.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * CSV implementation of {@link FileStorageService}. Registrations, job posting events and
 * application activity are appended to files in the data directory in addition to the database.
 * No password material is ever written.
 */
@Service
public class CsvFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CsvFileStorageService.class);

    public static final String SEEKER_HEADER =
            "created_at,id,username,first_name,last_name,email,phone,city,field,"
                    + "experience_years,education_level,military_status,status";
    public static final String POSTING_HEADER =
            "occurred_at,id,title,company,field,city,employment_type,min_experience_years,"
                    + "required_education,military_required,status,salary_min,salary_max";
    public static final String APPLICATION_HEADER =
            "occurred_at,reference_no,posting_title,applicant_username,status,cover_letter";

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path dataDirectory;
    private final Path seekerFile;
    private final Path postingFile;
    private final Path applicationFile;

    public CsvFileStorageService(@Value("${app.storage.data-dir:data}") String dataDirectory) {
        this.dataDirectory = Paths.get(dataDirectory).toAbsolutePath().normalize();
        this.seekerFile = this.dataDirectory.resolve("job-seekers.csv");
        this.postingFile = this.dataDirectory.resolve("job-postings.csv");
        this.applicationFile = this.dataDirectory.resolve("job-applications.csv");
        try {
            Files.createDirectories(this.dataDirectory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create data directory: " + this.dataDirectory, ex);
        }
    }

    @Override
    public synchronized void appendJobSeekerRecord(JobSeekerFileRecord record) {
        append(seekerFile, SEEKER_HEADER, seekerLine(record));
    }

    @Override
    public synchronized void appendJobPostingRecord(JobPostingFileRecord record) {
        append(postingFile, POSTING_HEADER, postingLine(record));
    }

    @Override
    public synchronized void appendApplicationRecord(JobApplicationFileRecord record) {
        append(applicationFile, APPLICATION_HEADER, applicationLine(record));
    }

    @Override
    public List<String> readJobSeekerRecords() {
        return readLines(seekerFile);
    }

    @Override
    public List<String> readJobPostingRecords() {
        return readLines(postingFile);
    }

    @Override
    public List<String> readApplicationRecords() {
        return readLines(applicationFile);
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

    private String seekerLine(JobSeekerFileRecord record) {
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
                escape(String.valueOf(record.experienceYears())),
                escape(record.educationLevel() == null ? "" : record.educationLevel().name()),
                escape(record.militaryStatus() == null ? "" : record.militaryStatus().name()),
                escape(record.accountStatus() == null ? "" : record.accountStatus().name()));
    }

    private String postingLine(JobPostingFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.createdAt())),
                escape(record.id() == null ? "" : record.id().toString()),
                escape(record.title()),
                escape(record.companyName()),
                escape(record.field() == null ? "" : record.field().name()),
                escape(record.city() == null ? "" : record.city().name()),
                escape(record.employmentType() == null ? "" : record.employmentType().name()),
                escape(String.valueOf(record.minExperienceYears())),
                escape(record.requiredEducation() == null ? "" : record.requiredEducation().name()),
                escape(String.valueOf(record.militaryRequired())),
                escape(record.status() == null ? "" : record.status().name()),
                escape(formatMoney(record.salaryMin())),
                escape(formatMoney(record.salaryMax())));
    }

    private String applicationLine(JobApplicationFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.occurredAt())),
                escape(record.referenceNo()),
                escape(record.postingTitle()),
                escape(record.applicantUsername()),
                escape(record.status() == null ? "" : record.status().name()),
                escape(record.coverLetter()));
    }

    private String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMAT.format(value);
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
