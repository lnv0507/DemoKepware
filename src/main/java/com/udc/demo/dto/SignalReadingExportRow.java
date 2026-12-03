package com.udc.demo.dto;

import java.time.Instant;
import java.util.UUID;

public record SignalReadingExportRow(
        Long id,
        UUID signalId,
        String messageId,
        Instant sourceTimestamp,
        Instant receivedAt,
        String valueText,
        Double valueNumeric,
        String quality,
        String mqttTopic,
        String rawPayload,
        UUID batchId,
        String publishMode
) {
}