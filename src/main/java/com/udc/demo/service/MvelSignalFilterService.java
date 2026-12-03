package com.udc.demo.service;

import com.udc.demo.dto.SignalReadingExportRow;
import org.mvel2.MVEL;
import org.mvel2.ParserContext;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class MvelSignalFilterService {

    private static final int MAX_EXPRESSION_LENGTH = 2_000;

    public Serializable compileExpression(String expression) {
        if (expression == null || expression.isBlank()) {
            return null;
        }

        String normalizedExpression = expression.trim();

        if (normalizedExpression.length() > MAX_EXPRESSION_LENGTH) {
            throw new IllegalArgumentException(
                    "MVEL expression must not exceed "
                            + MAX_EXPRESSION_LENGTH
                            + " characters"
            );
        }

        validateExpressionSecurity(normalizedExpression);

        try {
            ParserContext parserContext = createParserContext();

            return MVEL.compileExpression(
                    normalizedExpression,
                    parserContext
            );
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Invalid MVEL filter expression: "
                            + getExceptionMessage(exception),
                    exception
            );
        }
    }

    public boolean matches(
            Serializable compiledExpression,
            SignalReadingExportRow row
    ) {
        if (compiledExpression == null) {
            return true;
        }

        if (row == null) {
            return false;
        }

        Map<String, Object> variables = createVariables(row);

        try {
            Object result = MVEL.executeExpression(
                    compiledExpression,
                    variables
            );

            if (!(result instanceof Boolean)) {
                String resultType = result == null
                        ? "null"
                        : result.getClass().getName();

                throw new IllegalArgumentException(
                        "MVEL filter expression must return boolean, "
                                + "but returned: "
                                + resultType
                );
            }

            return (Boolean) result;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Failed to evaluate MVEL expression for "
                            + "signal-reading id="
                            + row.id()
                            + ": "
                            + getExceptionMessage(exception),
                    exception
            );
        }
    }

    private ParserContext createParserContext() {
        ParserContext parserContext = new ParserContext();

        parserContext.setStrongTyping(true);
        parserContext.setStrictTypeEnforcement(true);

        parserContext.addInput("id", Long.class);
        parserContext.addInput("signalId", UUID.class);
        parserContext.addInput("messageId", String.class);
        parserContext.addInput(
                "sourceTimestamp",
                java.time.Instant.class
        );
        parserContext.addInput(
                "receivedAt",
                java.time.Instant.class
        );
        parserContext.addInput("valueText", String.class);
        parserContext.addInput("valueNumeric", Double.class);
        parserContext.addInput("quality", String.class);
        parserContext.addInput("mqttTopic", String.class);
        parserContext.addInput("rawPayload", String.class);
        parserContext.addInput("batchId", UUID.class);
        parserContext.addInput("publishMode", String.class);

        return parserContext;
    }

    private Map<String, Object> createVariables(
            SignalReadingExportRow row
    ) {
        Map<String, Object> variables = new HashMap<>();

        variables.put("id", row.id());
        variables.put("signalId", row.signalId());
        variables.put("messageId", row.messageId());
        variables.put(
                "sourceTimestamp",
                row.sourceTimestamp()
        );
        variables.put("receivedAt", row.receivedAt());
        variables.put("valueText", row.valueText());
        variables.put("valueNumeric", row.valueNumeric());
        variables.put("quality", row.quality());
        variables.put("mqttTopic", row.mqttTopic());
        variables.put("rawPayload", row.rawPayload());
        variables.put("batchId", row.batchId());
        variables.put("publishMode", row.publishMode());

        return variables;
    }

    private void validateExpressionSecurity(String expression) {
        String normalized = expression.toLowerCase(Locale.ROOT);

        String[] forbiddenTokens = {
                "runtime",
                "processbuilder",
                "classloader",
                "getclass",
                "class.forname",
                "system.",
                "java.io",
                "java.nio",
                "java.net",
                "javax.",
                "jakarta.",
                "springframework",
                "new ",
                "import ",
                "@java",
                "exec(",
                "for(",
                "for (",
                "while(",
                "while ("
        };

        for (String token : forbiddenTokens) {
            if (normalized.contains(token)) {
                throw new IllegalArgumentException(
                        "Forbidden content in MVEL expression: "
                                + token.trim()
                );
            }
        }
    }

    private String getExceptionMessage(Exception exception) {
        if (exception.getMessage() == null
                || exception.getMessage().isBlank()) {
            return exception.getClass().getSimpleName();
        }

        return exception.getMessage();
    }
}