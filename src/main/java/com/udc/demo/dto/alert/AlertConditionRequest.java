package com.udc.demo.dto.alert;

import com.udc.demo.enums.AlertConditionOperator;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AlertConditionRequest(

        @NotNull(message = "signalId is required")
        UUID signalId,

        @NotNull(message = "operator is required")
        AlertConditionOperator operator,

        @Size(
                max = 1000,
                message = "comparisonValue must not exceed 1000 characters"
        )
        String comparisonValue,

        @Size(
                max = 1000,
                message = "secondComparisonValue must not exceed 1000 characters"
        )
        String secondComparisonValue,

        @Min(
                value = 0,
                message = "conditionOrder must be greater than or equal to 0"
        )
        int conditionOrder
) {
}