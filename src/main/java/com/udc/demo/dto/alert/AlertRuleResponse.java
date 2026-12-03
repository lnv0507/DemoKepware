package com.udc.demo.dto.alert;

import com.udc.demo.enums.AlertConditionLogic;
import com.udc.demo.enums.AlertSeverity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AlertRuleResponse(
        UUID id,
        String ruleName,
        String description,
        AlertConditionLogic conditionLogic,
        AlertSeverity severity,
        String alertMessage,
        boolean enabled,
        long cooldownSeconds,
        Instant createdAt,
        Instant updatedAt,
        List<AlertConditionResponse> conditions
) {
}