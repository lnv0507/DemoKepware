package com.udc.demo.service.alert;

import com.udc.demo.dto.alert.ConditionEvaluationResult;
import com.udc.demo.entity.*;
import com.udc.demo.enums.AlertConditionLogic;
import com.udc.demo.enums.AlertStatus;
import com.udc.demo.repository.alert.AlertRepository;
import com.udc.demo.repository.alert.AlertRuleRepository;
import com.udc.demo.repository.SignalReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEvaluationService {

    private final AlertRuleRepository alertRuleRepository;
    private final AlertRepository alertRepository;
    private final SignalReadingRepository signalReadingRepository;
    private final AlertConditionMvelService mvelService;
    private final ObjectMapper objectMapper;

    @Transactional
    public void evaluate(UUID triggerSignalId) {
        List<AlertRuleEntity> rules =
                alertRuleRepository
                        .findDistinctByEnabledTrueAndConditionsSignalId(
                                triggerSignalId
                        );

        for (AlertRuleEntity rule : rules) {
            try {
                evaluateRule(rule, triggerSignalId);
            } catch (Exception exception) {
                log.error(
                        "Failed to evaluate alert rule: "
                                + "ruleId={}, triggerSignalId={}",
                        rule.getId(),
                        triggerSignalId,
                        exception
                );
            }
        }
    }

    private void evaluateRule(
            AlertRuleEntity rule,
            UUID triggerSignalId
    ) {

        if (rule.getConditions().isEmpty()) {
            return;
        }

        boolean overallMatched =
                rule.getConditionLogic()
                        == AlertConditionLogic.ALL;

        StringBuilder summary = new StringBuilder();

        Map<String, Object> signalSnapshot =
                new LinkedHashMap<>();

        for (AlertConditionEntity condition
                : rule.getConditions()) {

            UUID signalId =
                    condition.getSignal().getId();

            SignalReadingEntity latestReading =
                    signalReadingRepository
                            .findFirstBySignal_IdOrderBySourceTimestampDesc(
                                    signalId
                            ).orElse(null);;

            boolean conditionMatched = false;
            String expression = "missing reading";

            if (latestReading != null) {
                ConditionEvaluationResult result =
                        mvelService.evaluate(
                                condition,
                                latestReading
                        );

                conditionMatched = result.matched();
                expression = result.expression();
            }

            signalSnapshot.put(
                    signalId.toString(),
                    createSignalSnapshot(
                            condition,
                            latestReading,
                            conditionMatched
                    )
            );

            appendSummary(
                    summary,
                    rule.getConditionLogic(),
                    condition,
                    conditionMatched,
                    expression
            );

            if (rule.getConditionLogic()
                    == AlertConditionLogic.ALL) {
                overallMatched =
                        overallMatched && conditionMatched;
            } else {
                overallMatched =
                        overallMatched || conditionMatched;
            }
        }

        if (!overallMatched) {
            return;
        }

        if (isInCooldown(rule)) {
            return;
        }

        AlertEntity alert = new AlertEntity();

        alert.setRule(rule);
        alert.setTriggerSignalId(triggerSignalId);
        alert.setSeverity(rule.getSeverity());
        alert.setStatus(AlertStatus.OPEN);
        alert.setMessage(rule.getAlertMessage());
        alert.setExpressionSummary(
                summary.toString()
        );
        alert.setSignalValuesJson(
                objectMapper.writeValueAsString(
                        signalSnapshot
                )
        );
        alert.setTriggeredAt(Instant.now());

        AlertEntity saved = alertRepository.save(alert);

        log.info(
                "Alert stored: alertId={}, ruleId={}, "
                        + "assetCode={}, severity={}",
                saved.getId(),
                rule.getId(),
                rule.getSeverity()
        );
    }

    private boolean isInCooldown(
            AlertRuleEntity rule
    ) {
        if (rule.getCooldownSeconds() <= 0) {
            return false;
        }

        return alertRepository
                .findFirstByRuleIdOrderByTriggeredAtDesc(
                        rule.getId()
                )
                .map(lastAlert -> {
                    Instant allowedAt =
                            lastAlert.getTriggeredAt()
                                    .plusSeconds(
                                            rule.getCooldownSeconds()
                                    );

                    return Instant.now().isBefore(allowedAt);
                })
                .orElse(false);
    }

    private Map<String, Object> createSignalSnapshot(
            AlertConditionEntity condition,
            SignalReadingEntity reading,
            boolean matched
    ) {
        Map<String, Object> snapshot =
                new LinkedHashMap<>();

        snapshot.put(
                "operator",
                condition.getOperator().name()
        );
        snapshot.put(
                "comparisonValue",
                condition.getComparisonValue()
        );
        snapshot.put(
                "secondComparisonValue",
                condition.getSecondComparisonValue()
        );
        snapshot.put("matched", matched);

        if (reading != null) {
            snapshot.put(
                    "readingId",
                    reading.getId()
            );
            snapshot.put(
                    "valueNumeric",
                    reading.getValueNumeric()
            );
            snapshot.put(
                    "valueText",
                    reading.getValueText()
            );
            snapshot.put(
                    "quality",
                    reading.getQuality()
            );
            snapshot.put(
                    "sourceTimestamp",
                    reading.getSourceTimestamp()
            );
        }

        return snapshot;
    }

    private void appendSummary(
            StringBuilder summary,
            AlertConditionLogic logic,
            AlertConditionEntity condition,
            boolean matched,
            String expression
    ) {
        if (!summary.isEmpty()) {
            summary.append(
                    logic == AlertConditionLogic.ALL
                            ? " AND "
                            : " OR "
            );
        }

        summary.append("[signalId=")
                .append(condition.getSignal().getId())
                .append(", operator=")
                .append(condition.getOperator())
                .append(", matched=")
                .append(matched)
                .append(", expression=")
                .append(expression)
                .append("]");
    }
}