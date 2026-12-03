package com.udc.demo.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class SignalReadingExportRequest {

    private String fileName;

    private UUID signalId;

    private UUID batchId;

    private String publishMode;

    private String quality;

    private Instant fromTime;

    private Instant toTime;

    private String filterExpression;
}