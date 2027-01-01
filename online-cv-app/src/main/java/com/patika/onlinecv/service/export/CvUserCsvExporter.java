package com.patika.onlinecv.service.export;

import org.springframework.stereotype.Component;

import com.patika.onlinecv.service.CvUserFileRecord;

@Component
public class CvUserCsvExporter extends AbstractCsvExporter<CvUserFileRecord> {

    public static final String HEADER =
            "created_at,id,username,first_name,last_name,email,phone,city,field,headline,"
                    + "experience_years,education_level,school_name,military_status,"
                    + "retention_period,cv_retention_until,kvkk_consent,status";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(CvUserFileRecord record) {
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
}
