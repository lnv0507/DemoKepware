package com.udc.demo.config;

import com.udc.demo.service.KepwareTelemetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MqttMessageHandler {

        private final KepwareTelemetryService telemetryService;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(
            @Payload String payload,
            @Header(MqttHeaders.RECEIVED_TOPIC) String topic) {
        switch (topic) {
            case "iotgateway/cycle", "iotgateway/onchange" -> {
                try {
                    telemetryService.process(topic, payload);
                } catch (Exception e) {
                    log.error("Failed to process MQTT payload from topic {}", topic, e);
                }
            }
            default -> log.warn("Unsupported topic {}", topic);
        }
    }
}
