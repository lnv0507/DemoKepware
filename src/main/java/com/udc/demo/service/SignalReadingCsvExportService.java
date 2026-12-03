package com.udc.demo.service;

import com.udc.demo.dto.SignalReadingExportRequest;
import com.udc.demo.dto.SignalReadingExportResult;
import com.udc.demo.dto.SignalReadingExportRow;
import com.udc.demo.repository.SignalReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SignalReadingCsvExportService {

    private static final int BATCH_SIZE = 5_000;

    private static final Instant DEFAULT_FROM_TIME =
            Instant.parse("1970-01-01T00:00:00Z");

    private static final Instant DEFAULT_TO_TIME =
            Instant.parse("9999-12-31T23:59:59.999999Z");

    private static final DateTimeFormatter INSTANT_FORMATTER =
            DateTimeFormatter.ISO_INSTANT;

    private final SignalReadingRepository signalReadingRepository;

    private final MvelSignalFilterService mvelSignalFilterService;

    public SignalReadingExportResult exportCsv(
            OutputStream outputStream,
            SignalReadingExportRequest request
    ) throws IOException {

        validateRequest(request);

        Instant effectiveFromTime = request.getFromTime() == null
                ? DEFAULT_FROM_TIME
                : request.getFromTime();

        Instant effectiveToTime = request.getToTime() == null
                ? DEFAULT_TO_TIME
                : request.getToTime();

        String normalizedPublishMode =
                normalize(request.getPublishMode());

        String normalizedQuality =
                normalize(request.getQuality());

        Serializable compiledExpression =
                mvelSignalFilterService.compileExpression(
                        request.getFilterExpression()
                );

        long lastId = 0L;
        long sourceRows = 0L;
        long exportedRows = 0L;
        long rejectedRows = 0L;

        writeUtf8Bom(outputStream);

        try (
                BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(
                                outputStream,
                                StandardCharsets.UTF_8
                        )
                );

                CSVPrinter csvPrinter = new CSVPrinter(
                        writer,
                        createCsvFormat()
                )
        ) {
            while (true) {
                List<SignalReadingExportRow> rows =
                        signalReadingRepository.findExportBatch(
                                lastId,
                                request.getSignalId(),
                                request.getBatchId(),
                                normalizedPublishMode,
                                normalizedQuality,
                                effectiveFromTime,
                                effectiveToTime,
                                PageRequest.of(0, BATCH_SIZE)
                        );

                if (rows.isEmpty()) {
                    break;
                }

                sourceRows += rows.size();

                for (SignalReadingExportRow row : rows) {
                    boolean accepted =
                            mvelSignalFilterService.matches(
                                    compiledExpression,
                                    row
                            );

                    if (!accepted) {
                        rejectedRows++;
                        continue;
                    }

                    printRow(csvPrinter, row);
                    exportedRows++;
                }

                /*
                 * Luôn cập nhật lastId theo dòng cuối cùng được đọc
                 * từ database, không theo dòng vượt qua MVEL.
                 */
                lastId = rows.get(rows.size() - 1).id();

                csvPrinter.flush();

                log.debug(
                        "CSV export batch completed: "
                                + "sourceRows={}, "
                                + "exportedRows={}, "
                                + "rejectedRows={}, "
                                + "lastId={}",
                        sourceRows,
                        exportedRows,
                        rejectedRows,
                        lastId
                );

                if (rows.size() < BATCH_SIZE) {
                    break;
                }
            }
        }

        SignalReadingExportResult result =
                new SignalReadingExportResult(
                        sourceRows,
                        exportedRows,
                        rejectedRows,
                        normalize(request.getFilterExpression())
                );

        log.info(
                "Signal-reading CSV export completed: "
                        + "sourceRows={}, "
                        + "exportedRows={}, "
                        + "rejectedRows={}, "
                        + "expression={}",
                result.sourceRows(),
                result.exportedRows(),
                result.rejectedRows(),
                result.appliedExpression()
        );

        return result;
    }

    private CSVFormat createCsvFormat() {
        return CSVFormat.DEFAULT.builder()
                .setHeader(
                        "ID",
                        "SIGNAL_ID",
                        "MESSAGE_ID",
                        "SOURCE_TIMESTAMP",
                        "RECEIVED_AT",
                        "VALUE_TEXT",
                        "VALUE_NUMERIC",
                        "QUALITY",
                        "MQTT_TOPIC",
                        "RAW_PAYLOAD",
                        "BATCH_ID",
                        "PUBLISH_MODE"
                )
                .setRecordSeparator("\r\n")
                .build();
    }

    private void printRow(
            CSVPrinter csvPrinter,
            SignalReadingExportRow row
    ) throws IOException {

        csvPrinter.printRecord(
                row.id(),
                row.signalId() == null
                        ? ""
                        : row.signalId().toString(),
                safeText(row.messageId()),
                formatInstant(row.sourceTimestamp()),
                formatInstant(row.receivedAt()),
                safeText(row.valueText()),
                row.valueNumeric() == null
                        ? ""
                        : row.valueNumeric(),
                safeText(row.quality()),
                safeText(row.mqttTopic()),
                safeText(row.rawPayload()),
                row.batchId() == null
                        ? ""
                        : row.batchId().toString(),
                safeText(row.publishMode())
        );
    }

    private void validateRequest(
            SignalReadingExportRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Export request must not be null"
            );
        }

        Instant fromTime = request.getFromTime();
        Instant toTime = request.getToTime();

        if (fromTime != null
                && toTime != null
                && !fromTime.isBefore(toTime)) {
            throw new IllegalArgumentException(
                    "fromTime must be earlier than toTime"
            );
        }
    }

    private void writeUtf8Bom(
            OutputStream outputStream
    ) throws IOException {
        outputStream.write(0xEF);
        outputStream.write(0xBB);
        outputStream.write(0xBF);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String formatInstant(Instant instant) {
        if (instant == null) {
            return "";
        }

        return INSTANT_FORMATTER.format(instant);
    }

    private String safeText(String value) {
        if (value == null) {
            return "";
        }

        if (value.startsWith("=")
                || value.startsWith("+")
                || value.startsWith("-")
                || value.startsWith("@")) {
            return "'" + value;
        }

        return value;
    }
}