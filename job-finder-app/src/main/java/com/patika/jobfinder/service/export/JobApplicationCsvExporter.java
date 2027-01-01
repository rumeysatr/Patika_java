package com.patika.jobfinder.service.export;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.service.JobApplicationFileRecord;

@Component
public class JobApplicationCsvExporter extends AbstractCsvExporter<JobApplicationFileRecord> {

    public static final String HEADER =
            "created_at,reference_no,posting_title,applicant_username,status,cover_letter";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(JobApplicationFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.occurredAt())),
                escape(record.referenceNo()),
                escape(record.postingTitle()),
                escape(record.applicantUsername()),
                escape(record.status() == null ? "" : record.status().name()),
                escape(record.coverLetter()));
    }
}
