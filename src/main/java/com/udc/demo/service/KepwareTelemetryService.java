package com.udc.demo.service;

import com.udc.demo.dto.KepwareMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor

public class KepwareTelemetryService {

    private final ObjectMapper objectMapper;

    private final TelemetryPersistenceService persistenceService;

    public void process(
            String mqttTopic,
            String rawPayload) {

        try {

            KepwareMessage message = objectMapper.readValue(rawPayload, KepwareMessage.class);

            if (message.getValues() == null || message.getValues().isEmpty()) {
                log.warn("MQTT payload contains no tag values. topic={}", mqttTopic);
                return;
            }

            log.info("MQTT received {} tag(s)", message.getValues().size());

            persistenceService.saveTags(
                    mqttTopic,
                    rawPayload,
                    message.getValues());

        } catch (Exception ex) {

            log.error(
                    "MQTT processing failed. topic={}, payload={}",
                    mqttTopic,
                    rawPayload,
                    ex);
        }
    }
}