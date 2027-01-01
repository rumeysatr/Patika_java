package com.patika.atm.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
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
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * CSV implementation of {@link FileStorageService}. Registration and every completed
 * transaction are appended to {@code data/customers.csv} and {@code data/transactions.csv}
 * in addition to being saved in the database. No password material is ever written.
 */
@Service
public class CsvFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(CsvFileStorageService.class);

    public static final String CUSTOMER_HEADER =
            "created_at,id,username,full_name,email,status,balance";
    public static final String TRANSACTION_HEADER =
            "created_at,reference_no,type,status,amount,source_username,target_username,"
                    + "source_balance_after,target_balance_after,description";

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path dataDirectory;
    private final Path customerFile;
    private final Path transactionFile;

    public CsvFileStorageService(@Value("${app.storage.data-dir:data}") String dataDirectory) {
        this.dataDirectory = Paths.get(dataDirectory).toAbsolutePath().normalize();
        this.customerFile = this.dataDirectory.resolve("customers.csv");
        this.transactionFile = this.dataDirectory.resolve("transactions.csv");
        try {
            Files.createDirectories(this.dataDirectory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create data directory: " + this.dataDirectory, ex);
        }
    }

    @Override
    public synchronized void appendCustomerRecord(CustomerFileRecord record) {
        append(customerFile, CUSTOMER_HEADER, customerLine(record));
    }

    @Override
    public synchronized void appendTransactionRecord(TransactionFileRecord record) {
        append(transactionFile, TRANSACTION_HEADER, transactionLine(record));
    }

    @Override
    public List<String> readCustomerRecords() {
        return readLines(customerFile);
    }

    @Override
    public List<String> readTransactionRecords() {
        return readLines(transactionFile);
    }

    @Override
    public void writeCustomersCsv(Writer writer, List<CustomerFileRecord> records) throws IOException {
        writeCsv(writer, CUSTOMER_HEADER, records.stream().map(this::customerLine).toList());
    }

    @Override
    public void writeTransactionsCsv(Writer writer, List<TransactionFileRecord> records) throws IOException {
        writeCsv(writer, TRANSACTION_HEADER, records.stream().map(this::transactionLine).toList());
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

    private void writeCsv(Writer writer, String header, List<String> lines) throws IOException {
        String body = lines.isEmpty() ? "" : lines.stream().collect(Collectors.joining(System.lineSeparator()));
        writer.write(header);
        writer.write(System.lineSeparator());
        if (!body.isEmpty()) {
            writer.write(body);
            writer.write(System.lineSeparator());
        }
    }

    private String customerLine(CustomerFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.createdAt())),
                escape(record.id() == null ? "" : record.id().toString()),
                escape(record.username()),
                escape(record.fullName()),
                escape(record.email()),
                escape(record.status()),
                escape(formatMoney(record.balance())));
    }

    private String transactionLine(TransactionFileRecord record) {
        return String.join(",",
                escape(formatTimestamp(record.createdAt())),
                escape(record.referenceNo()),
                escape(record.type()),
                escape(record.status()),
                escape(formatMoney(record.amount())),
                escape(record.sourceUsername()),
                escape(record.targetUsername()),
                escape(formatMoney(record.sourceBalanceAfter())),
                escape(formatMoney(record.targetBalanceAfter())),
                escape(record.description()));
    }

    private String formatMoney(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMAT.format(value);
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
