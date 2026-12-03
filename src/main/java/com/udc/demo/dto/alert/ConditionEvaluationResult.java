package com.udc.demo.dto.alert;

import java.util.UUID;

public record ConditionEvaluationResult(
        UUID conditionId,
        UUID signalId,
        boolean matched,
        String expression,
        Object actualValue,
        String expectedValue,
        String secondExpectedValue
) {
}