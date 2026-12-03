package com.udc.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mqtt")
public record MqttProperties(
        String brokerUrl,
        String clientId,
        String username,
        String password,
        String topic,
        Integer qos,
        Long completionTimeoutMs) {

    public int effectiveQos() {
        return qos == null ? 1 : qos;
    }

    public long effectiveCompletionTimeoutMs() {
        return completionTimeoutMs == null ? 10_000L : completionTimeoutMs;
    }
}
