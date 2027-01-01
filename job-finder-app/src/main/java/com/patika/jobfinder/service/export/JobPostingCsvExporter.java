package com.patika.jobfinder.service.export;

import org.springframework.stereotype.Component;

import com.patika.jobfinder.service.JobPostingFileRecord;

@Component
public class JobPostingCsvExporter extends AbstractCsvExporter<JobPostingFileRecord> {

    public static final String HEADER =
            "created_at,id,title,company,field,city,employment_type,min_experience_years,"
                    + "required_education,military_required,status,salary_min,salary_max";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(JobPostingFileRecord record) {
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
}
