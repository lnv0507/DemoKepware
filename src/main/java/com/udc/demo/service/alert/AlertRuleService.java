package com.udc.demo.service.alert;

import com.udc.demo.dto.alert.AlertConditionRequest;
import com.udc.demo.dto.alert.AlertConditionResponse;
import com.udc.demo.dto.alert.AlertRuleRequest;
import com.udc.demo.dto.alert.AlertRuleResponse;
import com.udc.demo.entity.AlertConditionEntity;
import com.udc.demo.entity.AlertRuleEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.enums.AlertConditionOperator;
import com.udc.demo.repository.alert.AlertRuleRepository;
import com.udc.demo.repository.SignalMasterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlertRuleService {

    private final AlertRuleRepository alertRuleRepository;
    private final SignalMasterRepository signalMasterRepository;

    @Transactional
    public AlertRuleResponse create(
            AlertRuleRequest request
    ) {
        Map<UUID, SignalMasterEntity> signals =
                loadSignals(request.conditions());

        AlertRuleEntity rule = new AlertRuleEntity();

        applyRule(rule, request, signals);

        return toResponse(
                alertRuleRepository.save(rule)
        );
    }

    @Transactional
    public AlertRuleResponse update(
            UUID ruleId,
            AlertRuleRequest request
    ) {
        AlertRuleEntity rule = getRuleEntity(ruleId);

        Map<UUID, SignalMasterEntity> signals =
                loadSignals(request.conditions());

        rule.removeAllConditions();

        applyRule(rule, request, signals);

        return toResponse(
                alertRuleRepository.save(rule)
        );
    }

    @Transactional
    public void delete(UUID ruleId) {
        AlertRuleEntity rule =
                alertRuleRepository.findById(ruleId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Alert rule not found: "
                                                + ruleId
                                )
                        );

        alertRuleRepository.delete(rule);
    }

    @Transactional(readOnly = true)
    public AlertRuleResponse getById(UUID ruleId) {
        return toResponse(getRuleEntity(ruleId));
    }

    @Transactional(readOnly = true)
    public List<AlertRuleResponse> getAll() {
        return alertRuleRepository
                .findDistinctByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Map<UUID, SignalMasterEntity> loadSignals(
            List<AlertConditionRequest> conditions
    ) {
        Set<UUID> requestedIds =
                conditions.stream()
                        .map(AlertConditionRequest::signalId)
                        .collect(Collectors.toSet());

        List<SignalMasterEntity> signals =
                signalMasterRepository.findAllByIdIn(
                        requestedIds
                );

        Set<UUID> foundIds =
                signals.stream()
                        .map(SignalMasterEntity::getId)
                        .collect(Collectors.toSet());

        Set<UUID> missingIds =
                new HashSet<>(requestedIds);

        missingIds.removeAll(foundIds);

        if (!missingIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Signals not found: " + missingIds
            );
        }

        return signals.stream()
                .collect(
                        Collectors.toMap(
                                SignalMasterEntity::getId,
                                Function.identity()
                        )
                );
    }

    private void applyRule(
            AlertRuleEntity rule,
            AlertRuleRequest request,
            Map<UUID, SignalMasterEntity> signals
    ) {
        rule.setRuleName(
                normalizeRequired(request.ruleName())
        );
        rule.setDescription(
                normalizeNullable(request.description())
        );
        rule.setConditionLogic(request.conditionLogic());
        rule.setSeverity(request.severity());
        rule.setAlertMessage(
                normalizeRequired(request.alertMessage())
        );
        rule.setEnabled(request.enabled());
        rule.setCooldownSeconds(
                request.cooldownSeconds()
        );

        Set<Integer> orders = new HashSet<>();

        for (AlertConditionRequest item
                : request.conditions()) {

            validateCondition(item);

            if (!orders.add(item.conditionOrder())) {
                throw new IllegalArgumentException(
                        "Duplicate conditionOrder: "
                                + item.conditionOrder()
                );
            }

            AlertConditionEntity condition =
                    new AlertConditionEntity();

            condition.setSignal(
                    signals.get(item.signalId())
            );
            condition.setOperator(item.operator());
            condition.setComparisonValue(
                    normalizeNullable(
                            item.comparisonValue()
                    )
            );
            condition.setSecondComparisonValue(
                    normalizeNullable(
                            item.secondComparisonValue()
                    )
            );
            condition.setConditionOrder(
                    item.conditionOrder()
            );

            rule.addCondition(condition);
        }
    }

    private AlertRuleEntity getRuleEntity(UUID ruleId) {
        return alertRuleRepository
                .findDetailById(ruleId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Alert rule not found: "
                                        + ruleId
                        )
                );
    }

    private AlertRuleResponse toResponse(
            AlertRuleEntity rule
    ) {
        List<AlertConditionResponse> conditions =
                rule.getConditions()
                        .stream()
                        .map(condition ->
                                new AlertConditionResponse(
                                        condition.getId(),
                                        condition
                                                .getSignal()
                                                .getId(),
                                        condition.getOperator(),
                                        condition
                                                .getComparisonValue(),
                                        condition
                                                .getSecondComparisonValue(),
                                        condition
                                                .getConditionOrder()
                                )
                        )
                        .toList();

        return new AlertRuleResponse(
                rule.getId(),
                rule.getRuleName(),
                rule.getDescription(),
                rule.getConditionLogic(),
                rule.getSeverity(),
                rule.getAlertMessage(),
                rule.isEnabled(),
                rule.getCooldownSeconds(),
                rule.getCreatedAt(),
                rule.getUpdatedAt(),
                conditions
        );
    }

    private String normalizeRequired(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Required value must not be blank"
            );
        }

        return value.trim();
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void validateCondition(
            AlertConditionRequest condition
    ) {
        AlertConditionOperator operator = condition.operator();

        boolean requiresNoValue =
                operator == AlertConditionOperator.IS_NULL
                        || operator == AlertConditionOperator.IS_NOT_NULL;

        if (!requiresNoValue
                && isBlank(condition.comparisonValue())) {
            throw new IllegalArgumentException(
                    "comparisonValue is required for operator "
                            + operator
            );
        }

        if (operator == AlertConditionOperator.BETWEEN
                && isBlank(condition.secondComparisonValue())) {
            throw new IllegalArgumentException(
                    "secondComparisonValue is required for BETWEEN"
            );
        }

        boolean numericOperator =
                operator == AlertConditionOperator.GT
                        || operator == AlertConditionOperator.GTE
                        || operator == AlertConditionOperator.LT
                        || operator == AlertConditionOperator.LTE
                        || operator == AlertConditionOperator.BETWEEN;

        if (numericOperator) {
            validateNumericValue(
                    condition.comparisonValue(),
                    "comparisonValue"
            );

            if (operator == AlertConditionOperator.BETWEEN) {
                validateNumericValue(
                        condition.secondComparisonValue(),
                        "secondComparisonValue"
                );
            }
        }
    }

    private void validateNumericValue(
            String value,
            String fieldName
    ) {
        try {
            Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be numeric: " + value
            );
        }
    }

    // Giữ nguyên validateCondition, normalizeRequired,
    // normalizeNullable và isBlank từ bản trước.
}