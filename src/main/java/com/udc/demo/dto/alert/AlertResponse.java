package com.udc.demo.dto.alert;

import com.udc.demo.enums.AlertSeverity;
import com.udc.demo.enums.AlertStatus;

import java.time.Instant;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        UUID ruleId,
        UUID triggerSignalId,
        AlertSeverity severity,
        AlertStatus status,
        String message,
        String expressionSummary,
        String signalValuesJson,
        Instant triggeredAt,
        Instant acknowledgedAt,
        String acknowledgedBy,
        Instant resolvedAt,
        String resolvedBy
) {
}