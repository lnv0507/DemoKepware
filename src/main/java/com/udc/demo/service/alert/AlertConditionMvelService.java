package com.udc.demo.service.alert;

import com.udc.demo.dto.alert.ConditionEvaluationResult;
import com.udc.demo.entity.AlertConditionEntity;
import com.udc.demo.entity.SignalReadingEntity;
import org.mvel2.MVEL;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

@Service
public class AlertConditionMvelService {

    public ConditionEvaluationResult evaluate(
            AlertConditionEntity condition,
            SignalReadingEntity reading
    ) {

        if (condition == null) {
            throw new IllegalArgumentException(
                    "Alert condition must not be null"
            );
        }
        String expression = buildExpression(condition);

        Serializable compiledExpression =
                MVEL.compileExpression(expression);

        Map<String, Object> variables =
                createVariables(condition, reading);

        Object result = MVEL.executeExpression(
                compiledExpression,
                variables
        );

        if (!(result instanceof Boolean matched)) {
            throw new IllegalStateException(
                    "MVEL condition must return boolean"
            );
        }

        return new ConditionEvaluationResult(
                condition.getId(),
                condition.getSignal().getId(),
                matched,
                expression,
                resolveActualValue(reading),
                condition.getComparisonValue(),
                condition.getSecondComparisonValue()
        );
    }

    private Object resolveActualValue(
            SignalReadingEntity reading
    ) {
        if (reading.getValueNumeric() != null) {
            return reading.getValueNumeric();
        }

        return reading.getValueText();
    }

    private String buildExpression(
            AlertConditionEntity condition
    ) {
        return switch (condition.getOperator()) {
            case EQ ->
                    "(valueNumeric != null "
                            + "&& comparisonNumeric != null)"
                            + " ? valueNumeric == comparisonNumeric"
                            + " : valueText == comparisonText";

            case NE ->
                    "(valueNumeric != null "
                            + "&& comparisonNumeric != null)"
                            + " ? valueNumeric != comparisonNumeric"
                            + " : valueText != comparisonText";

            case GT ->
                    "valueNumeric != null"
                            + " && comparisonNumeric != null"
                            + " && valueNumeric > comparisonNumeric";

            case GTE ->
                    "valueNumeric != null"
                            + " && comparisonNumeric != null"
                            + " && valueNumeric >= comparisonNumeric";

            case LT ->
                    "valueNumeric != null"
                            + " && comparisonNumeric != null"
                            + " && valueNumeric < comparisonNumeric";

            case LTE ->
                    "valueNumeric != null"
                            + " && comparisonNumeric != null"
                            + " && valueNumeric <= comparisonNumeric";

            case BETWEEN ->
                    "valueNumeric != null"
                            + " && comparisonNumeric != null"
                            + " && secondComparisonNumeric != null"
                            + " && valueNumeric >= comparisonNumeric"
                            + " && valueNumeric <= "
                            + "secondComparisonNumeric";

            case CONTAINS ->
                    "valueText != null"
                            + " && comparisonText != null"
                            + " && valueText.contains("
                            + "comparisonText)";

            case STARTS_WITH ->
                    "valueText != null"
                            + " && comparisonText != null"
                            + " && valueText.startsWith("
                            + "comparisonText)";

            case ENDS_WITH ->
                    "valueText != null"
                            + " && comparisonText != null"
                            + " && valueText.endsWith("
                            + "comparisonText)";

            case IS_NULL ->
                    "valueNumeric == null "
                            + "&& valueText == null";

            case IS_NOT_NULL ->
                    "valueNumeric != null "
                            + "|| valueText != null";
        };
    }

    private Map<String, Object> createVariables(
            AlertConditionEntity condition,
            SignalReadingEntity reading
    ) {
        Map<String, Object> variables =
                new HashMap<>();

        variables.put(
                "valueNumeric",
                reading == null
                        ? null
                        : reading.getValueNumeric()
        );

        variables.put(
                "valueText",
                reading == null
                        ? null
                        : reading.getValueText()
        );

        variables.put(
                "comparisonNumeric",
                parseNumber(
                        condition.getComparisonValue()
                )
        );

        variables.put(
                "secondComparisonNumeric",
                parseNumber(
                        condition
                                .getSecondComparisonValue()
                )
        );

        variables.put(
                "comparisonText",
                condition.getComparisonValue()
        );

        return variables;
    }

    private Double parseNumber(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Double.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }


}