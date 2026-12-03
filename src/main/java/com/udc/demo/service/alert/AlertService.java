package com.udc.demo.service.alert;

import com.udc.demo.dto.alert.AlertResponse;
import com.udc.demo.entity.AlertEntity;
import com.udc.demo.enums.AlertStatus;
import com.udc.demo.repository.alert.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;

    @Transactional(readOnly = true)
    public List<AlertResponse> getAll() {
        return alertRepository
                .findAllByOrderByTriggeredAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlertResponse getById(UUID alertId) {
        return toResponse(getEntity(alertId));
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getByStatus(
            AlertStatus status
    ) {
        return alertRepository
                .findByStatusOrderByTriggeredAtDesc(status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AlertResponse acknowledge(
            UUID alertId,
            String acknowledgedBy
    ) {
        AlertEntity alert = getEntity(alertId);

        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw new IllegalStateException(
                    "Resolved alert cannot be acknowledged"
            );
        }

        alert.setStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedAt(Instant.now());
        alert.setAcknowledgedBy(
                normalizeUsername(acknowledgedBy)
        );

        return toResponse(alert);
    }

    @Transactional
    public AlertResponse resolve(
            UUID alertId,
            String resolvedBy
    ) {
        AlertEntity alert = getEntity(alertId);

        if (alert.getStatus() == AlertStatus.RESOLVED) {
            return toResponse(alert);
        }

        alert.setStatus(AlertStatus.RESOLVED);
        alert.setResolvedAt(Instant.now());
        alert.setResolvedBy(
                normalizeUsername(resolvedBy)
        );

        return toResponse(alert);
    }

    private AlertEntity getEntity(UUID alertId) {
        return alertRepository.findById(alertId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Alert not found: " + alertId
                        )
                );
    }

    private AlertResponse toResponse(
            AlertEntity alert
    ) {
        return new AlertResponse(
                alert.getId(),
                alert.getRule().getId(),
                alert.getTriggerSignalId(),
                alert.getSeverity(),
                alert.getStatus(),
                alert.getMessage(),
                alert.getExpressionSummary(),
                alert.getSignalValuesJson(),
                alert.getTriggeredAt(),
                alert.getAcknowledgedAt(),
                alert.getAcknowledgedBy(),
                alert.getResolvedAt(),
                alert.getResolvedBy()
        );
    }

    private String normalizeUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "username must not be blank"
            );
        }

        return username.trim();
    }
}