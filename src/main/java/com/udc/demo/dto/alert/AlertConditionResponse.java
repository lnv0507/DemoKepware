package com.udc.demo.dto.alert;

import com.udc.demo.enums.AlertConditionOperator;

import java.util.UUID;

public record AlertConditionResponse(
        UUID id,
        UUID signalId,
        AlertConditionOperator operator,
        String comparisonValue,
        String secondComparisonValue,
        int conditionOrder
) {
}