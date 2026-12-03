package com.udc.demo.service;

import com.udc.demo.dto.KepwareTagValue;
import com.udc.demo.dto.alert.LatestSignalValue;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.entity.SignalReadingEntity;
import com.udc.demo.repository.SignalMasterRepository;
import com.udc.demo.repository.SignalReadingRepository;
import com.udc.demo.service.alert.AlertEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TelemetryPersistenceService {

    private final SignalMasterRepository signalMasterRepository;
    private final SignalReadingRepository signalReadingRepository;
    private final LatestSignalValueService latestSignalValueService;
    private final AlertEvaluationService alertEvaluationService;

    @Transactional
    public void saveTags(
            String mqttTopic,
            String rawPayload,
            List<KepwareTagValue> tags
    ) {
        UUID batchId = UUID.randomUUID();

        String publishMode =
                mqttTopic.toLowerCase().contains("onchange")
                        ? "ON_CHANGE"
                        : "CYCLE";

        for (KepwareTagValue tag : tags) {
            SignalMasterEntity signal =
                    signalMasterRepository
                            .findByTagPath(tag.getId())
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Signal not found: "
                                                    + tag.getId()
                                    )
                            );

            SignalReadingEntity reading =
                    new SignalReadingEntity();

            reading.setSignal(signal);
            reading.setMessageId(
                    UUID.randomUUID().toString()
            );
            reading.setSourceTimestamp(
                    Instant.ofEpochMilli(tag.getT())
            );
            reading.setReceivedAt(Instant.now());
            reading.setQuality(
                    Boolean.TRUE.equals(tag.getQ())
                            ? "GOOD"
                            : "BAD"
            );
            reading.setMqttTopic(mqttTopic);
            reading.setRawPayload(rawPayload);
            reading.setBatchId(batchId);
            reading.setPublishMode(publishMode);

            Object value = tag.getV();

            reading.setValueText(
                    value == null
                            ? null
                            : String.valueOf(value)
            );

            if (value instanceof Number number) {
                reading.setValueNumeric(
                        number.doubleValue()
                );
            } else {
                reading.setValueNumeric(null);
            }

            SignalReadingEntity savedReading =
                    signalReadingRepository.save(reading);

            UUID signalId =
                    savedReading.getSignal().getId();

            latestSignalValueService.update(
                    new LatestSignalValue(
                            signalId,
                            savedReading.getValueText(),
                            savedReading.getValueNumeric(),
                            savedReading.getQuality(),
                            savedReading.getSourceTimestamp()
                    )
            );

            alertEvaluationService.evaluate(signalId);
        }
    }
}