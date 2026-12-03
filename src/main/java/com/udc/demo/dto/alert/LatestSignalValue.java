package com.udc.demo.dto.alert;

import java.time.Instant;
import java.util.UUID;

public record LatestSignalValue(
        UUID signalId,
        String valueText,
        Double valueNumeric,
        String quality,
        Instant sourceTimestamp
) {
}