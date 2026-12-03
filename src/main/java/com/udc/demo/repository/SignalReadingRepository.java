package com.udc.demo.repository;

import com.udc.demo.dto.SignalReadingExportRow;
import com.udc.demo.entity.SignalReadingEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SignalReadingRepository
        extends JpaRepository<SignalReadingEntity, Long> {

    @Query("""
        SELECT new com.udc.demo.dto.SignalReadingExportRow(
            sr.id,
            sr.signal.id,
            sr.messageId,
            sr.sourceTimestamp,
            sr.receivedAt,
            sr.valueText,
            sr.valueNumeric,
            sr.quality,
            sr.mqttTopic,
            sr.rawPayload,
            sr.batchId,
            sr.publishMode
        )
        FROM SignalReadingEntity sr
        WHERE sr.id > :lastId
          AND (:signalId IS NULL OR sr.signal.id = :signalId)
          AND (:batchId IS NULL OR sr.batchId = :batchId)
          AND (:publishMode IS NULL OR sr.publishMode = :publishMode)
          AND (:quality IS NULL OR sr.quality = :quality)
          AND sr.sourceTimestamp >= :fromTime
          AND sr.sourceTimestamp < :toTime
        ORDER BY sr.id ASC
        """)
    List<SignalReadingExportRow> findExportBatch(
            @Param("lastId") Long lastId,
            @Param("signalId") UUID signalId,
            @Param("batchId") UUID batchId,
            @Param("publishMode") String publishMode,
            @Param("quality") String quality,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    Optional<SignalReadingEntity>
    findFirstBySignal_IdOrderBySourceTimestampDesc(
            UUID signalId
    );
}