package com.patika.hr.service.export;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Template Method for CSV exports: header, then one line per record. Subclasses define
 * the columns and how a record is converted to a CSV row.
 */
public abstract class AbstractCsvExporter<T> {

    protected static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    protected static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    public final void export(Writer writer, List<T> records) throws IOException {
        writer.write(header());
        writer.write(System.lineSeparator());
        for (T record : records) {
            writer.write(row(record));
            writer.write(System.lineSeparator());
        }
    }

    protected abstract String header();

    protected abstract String row(T record);

    protected String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    protected String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMAT.format(value);
    }

    protected String formatDate(LocalDate value) {
        return value == null ? "" : DATE_FORMAT.format(value);
    }

    protected String formatMoney(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
