package com.patika.hr.service.export;

import org.springframework.stereotype.Component;

import com.patika.hr.service.EmployeeFileRecord;

@Component
public class EmployeeCsvExporter extends AbstractCsvExporter<EmployeeFileRecord> {

    public static final String HEADER =
            "created_at,id,username,full_name,email,department,position,employment_type,salary,hire_date,status";

    @Override
    protected String header() {
        return HEADER;
    }

    @Override
    protected String row(EmployeeFileRecord record) {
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
}
