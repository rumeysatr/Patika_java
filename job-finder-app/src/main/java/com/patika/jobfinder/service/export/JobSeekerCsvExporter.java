package com.patika.jobfinder.service.export;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.service.JobSeekerFileRecord;

@Component
public class JobSeekerCsvExporter extends AbstractCsvExporter<JobSeekerFileRecord> {

    public static final String HEADER =
            "created_at,id,username,first_name,last_name,email,phone,city,field,"
                    + "experience_years,education_level,military_status,status";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(JobSeekerFileRecord record) {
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
}
