package com.udc.demo.entity;

import com.udc.demo.enums.AlertConditionLogic;
import com.udc.demo.enums.AlertSeverity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "alert_rule")
@Getter
@Setter
@NoArgsConstructor
public class AlertRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(
            name = "rule_name",
            nullable = false,
            length = 200
    )
    private String ruleName;

    @Column(
            name = "description",
            length = 1000
    )
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "condition_logic",
            nullable = false,
            length = 20
    )
    private AlertConditionLogic conditionLogic;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "severity",
            nullable = false,
            length = 30
    )
    private AlertSeverity severity;

    @Column(
            name = "alert_message",
            nullable = false,
            length = 1000
    )
    private String alertMessage;

    @Column(
            name = "enabled",
            nullable = false
    )
    private boolean enabled = true;

    @Column(
            name = "cooldown_seconds",
            nullable = false
    )
    private long cooldownSeconds = 60L;

    @Column(
            name = "created_at",
            nullable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "rule",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("conditionOrder ASC")
    private List<AlertConditionEntity> conditions =
            new ArrayList<>();

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    public void addCondition(
            AlertConditionEntity condition
    ) {
        conditions.add(condition);
        condition.setRule(this);
    }

    public void removeAllConditions() {
        conditions.clear();
    }
}