package com.patika.hr.service.export;

import org.springframework.stereotype.Component;

import com.patika.hr.service.LeaveFileRecord;

@Component
public class LeaveCsvExporter extends AbstractCsvExporter<LeaveFileRecord> {

    public static final String HEADER =
            "created_at,reference_no,employee_username,leave_type,start_date,end_date,days,status,reason";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(LeaveFileRecord record) {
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
}
