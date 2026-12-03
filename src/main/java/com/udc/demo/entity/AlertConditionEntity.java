package com.udc.demo.entity;

import com.udc.demo.enums.AlertConditionOperator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "alert_condition",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_alert_condition_order",
                        columnNames = {
                                "rule_id",
                                "condition_order"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_alert_condition_rule",
                        columnList = "rule_id"
                ),
                @Index(
                        name = "idx_alert_condition_signal",
                        columnList = "signal_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AlertConditionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "rule_id",
            nullable = false
    )
    private AlertRuleEntity rule;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "signal_id",
            nullable = false
    )
    private SignalMasterEntity signal;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "operator",
            nullable = false,
            length = 30
    )
    private AlertConditionOperator operator;

    @Column(
            name = "comparison_value",
            length = 1000
    )
    private String comparisonValue;

    @Column(
            name = "second_comparison_value",
            length = 1000
    )
    private String secondComparisonValue;

    @Column(
            name = "condition_order",
            nullable = false
    )
    private int conditionOrder;
}