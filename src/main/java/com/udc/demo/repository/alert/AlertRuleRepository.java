package com.udc.demo.repository.alert;

import com.udc.demo.entity.AlertRuleEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRuleRepository
        extends JpaRepository<AlertRuleEntity, UUID> {

    @EntityGraph(attributePaths = {
            "conditions",
            "conditions.signal"
    })
    List<AlertRuleEntity>
    findDistinctByEnabledTrueAndConditionsSignalId(
            UUID signalId
    );

    @EntityGraph(attributePaths = {
            "conditions",
            "conditions.signal"
    })
    List<AlertRuleEntity>
    findDistinctByOrderByCreatedAtDesc();


    @EntityGraph(attributePaths = {
            "conditions",
            "conditions.signal"
    })
    @Query("""
        SELECT DISTINCT rule
        FROM AlertRuleEntity rule
        WHERE rule.id = :ruleId
        """)
    Optional<AlertRuleEntity> findDetailById(
            @Param("ruleId") UUID ruleId
    );
}