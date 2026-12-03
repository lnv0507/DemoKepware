package com.udc.demo.entity;

import com.udc.demo.enums.AlertSeverity;
import com.udc.demo.enums.AlertStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "alert",
        indexes = {
                @Index(
                        name = "idx_alert_asset_triggered",
                        columnList = "asset_code, triggered_at"
                ),
                @Index(
                        name = "idx_alert_rule_status",
                        columnList = "rule_id, status"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private AlertRuleEntity rule;

    @Column(
            name = "asset_code",
            nullable = false,
            length = 100
    )
    private String assetCode;

    @Column(name = "trigger_signal_id")
    private UUID triggerSignalId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "severity",
            nullable = false,
            length = 30
    )
    private AlertSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private AlertStatus status;

    @Column(
            name = "message",
            nullable = false,
            length = 1000
    )
    private String message;

    @Column(
            name = "expression_summary",
            nullable = false,
            length = 4000
    )
    private String expressionSummary;

    @Column(
            name = "signal_values_json",
            columnDefinition = "TEXT"
    )
    private String signalValuesJson;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "acknowledged_by", length = 200)
    private String acknowledgedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by", length = 200)
    private String resolvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();

        if (triggeredAt == null) {
            triggeredAt = now;
        }

        if (createdAt == null) {
            createdAt = now;
        }

        if (status == null) {
            status = AlertStatus.OPEN;
        }
    }
}