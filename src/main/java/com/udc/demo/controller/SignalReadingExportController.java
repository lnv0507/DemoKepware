package com.udc.demo.controller;

import com.udc.demo.dto.SignalReadingExportRequest;
import com.udc.demo.service.SignalReadingCsvExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/signal-readings")
@RequiredArgsConstructor
public class SignalReadingExportController {

    private static final DateTimeFormatter FILE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                    .withZone(ZoneOffset.UTC);

    private final SignalReadingCsvExportService exportService;

    @PostMapping(
            value = "/export/csv",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = "text/csv;charset=UTF-8"
    )
    public ResponseEntity<StreamingResponseBody> exportCsv(
            @RequestBody SignalReadingExportRequest request
    ) {
        String filename = resolveFileName(request.getFileName());

        StreamingResponseBody responseBody = outputStream ->
                exportService.exportCsv(
                        outputStream,
                        request
                );

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                "text/csv;charset=UTF-8"
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\""
                                + filename
                                + "\""
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(responseBody);
    }

    private String resolveFileName(String requestedFileName) {
        if (requestedFileName == null
                || requestedFileName.isBlank()) {
            return "signal_readings_"
                    + FILE_TIME_FORMAT.format(Instant.now())
                    + ".csv";
        }

        String safeFileName = requestedFileName
                .replaceAll("[^a-zA-Z0-9._-]", "_");

        if (!safeFileName.toLowerCase().endsWith(".csv")) {
            safeFileName += ".csv";
        }

        return safeFileName;
    }
}