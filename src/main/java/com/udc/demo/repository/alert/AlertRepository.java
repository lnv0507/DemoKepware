package com.udc.demo.repository.alert;

import com.udc.demo.entity.AlertEntity;
import com.udc.demo.enums.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepository
        extends JpaRepository<AlertEntity, UUID> {

    Optional<AlertEntity>
    findFirstByRuleIdOrderByTriggeredAtDesc(UUID ruleId);

    List<AlertEntity>
    findAllByOrderByTriggeredAtDesc();

    List<AlertEntity>
    findByStatusOrderByTriggeredAtDesc(AlertStatus status);
}