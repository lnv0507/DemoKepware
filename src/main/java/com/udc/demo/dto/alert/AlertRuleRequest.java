package com.udc.demo.dto.alert;

import com.udc.demo.enums.AlertConditionLogic;
import com.udc.demo.enums.AlertSeverity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AlertRuleRequest(

        @NotBlank(message = "ruleName is required")
        @Size(
                max = 200,
                message = "ruleName must not exceed 200 characters"
        )
        String ruleName,

        @Size(
                max = 1000,
                message = "description must not exceed 1000 characters"
        )
        String description,

        @NotNull(message = "conditionLogic is required")
        AlertConditionLogic conditionLogic,

        @NotNull(message = "severity is required")
        AlertSeverity severity,

        @NotBlank(message = "alertMessage is required")
        @Size(
                max = 1000,
                message = "alertMessage must not exceed 1000 characters"
        )
        String alertMessage,

        boolean enabled,

        @PositiveOrZero(
                message = "cooldownSeconds must be greater than or equal to 0"
        )
        long cooldownSeconds,

        @NotEmpty(message = "At least one condition is required")
        List<@Valid AlertConditionRequest> conditions
) {
}