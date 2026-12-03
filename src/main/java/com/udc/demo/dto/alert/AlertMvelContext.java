package com.udc.demo.dto.alert;

import java.time.Instant;
import java.util.UUID;

public record AlertMvelContext(
        Long readingId,
        UUID signalId,
        Double valueNumeric,
        String valueText,
        String quality,
        String publishMode,
        Instant sourceTimestamp,
        Double expectedNumeric,
        Double secondExpectedNumeric,
        String expectedText
) {
}