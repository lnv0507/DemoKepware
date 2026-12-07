package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.config.MqttProperties;
import com.udc.demo.dto.AssetDTO;
import com.udc.demo.dto.CreateMqttClientRequest;
import com.udc.demo.dto.CreateMqttIotItemRequest;
import com.udc.demo.exception.KepwareApiException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Shared Kepware HTTP & IoT Gateway MQTT synchronization helpers used by
 * {@link AssetService} and {@link SignalGroupService}.
 */
@Component
@RequiredArgsConstructor
public class KepwareMqttSyncHelper {

    private static final Logger log = LoggerFactory.getLogger(KepwareMqttSyncHelper.class);

    public static final String MQTT_CLIENTS_PATH = "/config/v1/project/_iot_gateway/mqtt_clients";

    private final KepwareConfigClient kepware;
    private final ObjectMapper objectMapper;
    private final MqttProperties mqttProperties;

    public String sanitizeIdentifier(String seriesNumber) {
        String cleaned = seriesNumber.replaceAll("[^A-Za-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException(
                    "seriesNumber must contain at least one alphanumeric character");
        }
        return cleaned;
    }

    public String mqttClientName(String safeSeries) {
        return "MQTT_" + safeSeries;
    }

    public String mqttClientPath(String clientName) {
        return MQTT_CLIENTS_PATH + "/" + encode(clientName);
    }

    public String iotItemPath(String clientName, String itemName) {
        return mqttClientPath(clientName) + "/iot_items/" + encode(itemName);
    }

    public String encode(String segment) {
        return UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8);
    }

    public boolean exists(String path) {
        try {
            kepware.get(path);
            return true;
        } catch (KepwareApiException ex) {
            if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                return false;
            }
            throw ex;
        }
    }

    public void quietDelete(String path) {
        try {
            kepware.delete(path);
        } catch (RuntimeException ex) {
            log.warn("Rollback could not delete {}: {}", path, ex.getMessage());
        }
    }

    public Object projectId(Object response) {
        Object id = response instanceof Map<?, ?> m ? m.get("PROJECT_ID") : null;
        if (id == null) {
            throw new IllegalStateException("PROJECT_ID was not returned by Kepware");
        }
        return id;
    }

    public String projectIdOrNull(Object response) {
        return response instanceof Map<?, ?> m && m.get("PROJECT_ID") != null
                ? String.valueOf(m.get("PROJECT_ID"))
                : null;
    }

    public boolean ensureMqttClient(String clientName, String safeSeries, AssetDTO.MqttDTO options) {
        if (exists(mqttClientPath(clientName))) {
            return false;
        }
        AssetDTO.MqttDTO o = options != null ? options : new AssetDTO.MqttDTO();
        int publishType = o.getPublishType() != null ? o.getPublishType() : 1;
        long rateMs = o.getRateMs() != null ? o.getRateMs() : 5000L;
        int qos = o.getQos() != null ? o.getQos() : mqttProperties.effectiveQos();

        String brokerUrl = hasText(o.getBrokerUrl()) ? o.getBrokerUrl().trim() : mqttProperties.brokerUrl();
        String topic = hasText(o.getTopic())
                ? o.getTopic().trim()
                : "iotgateway/" + (publishType == 1 ? "onchange" : "cycle") + "/" + safeSeries;

        String username = hasText(o.getUsername())
                ? o.getUsername().trim()
                : (hasText(mqttProperties.username()) ? mqttProperties.username() : null);
        String password = hasText(o.getPassword())
                ? o.getPassword()
                : (hasText(mqttProperties.password()) ? mqttProperties.password() : null);

        CreateMqttClientRequest body = new CreateMqttClientRequest();
        body.setName(clientName);
        body.setBrokerUrl(brokerUrl);
        body.setTopic(topic);
        body.setPublishType(publishType);
        body.setRateMs(rateMs);
        body.setQos(qos);
        body.setUsername(username);
        body.setPassword(password);

        kepware.post(MQTT_CLIENTS_PATH, json(body));
        return true;
    }

    public void updateMqttClient(String clientName, AssetDTO.MqttDTO o) {
        String path = mqttClientPath(clientName);
        Map<String, Object> updates = new LinkedHashMap<>();
        putIfNotNull(updates, "iot_gateway.MQTT_CLIENT_URL", hasText(o.getBrokerUrl()) ? o.getBrokerUrl().trim() : null);
        putIfNotNull(updates, "iot_gateway.MQTT_CLIENT_TOPIC", hasText(o.getTopic()) ? o.getTopic().trim() : null);
        putIfNotNull(updates, "iot_gateway.AGENTTYPES_PUBLISH_TYPE", o.getPublishType());
        putIfNotNull(updates, "iot_gateway.AGENTTYPES_RATE_MS", o.getRateMs());
        putIfNotNull(updates, "iot_gateway.MQTT_CLIENT_QOS", o.getQos());
        putIfNotNull(updates, "iot_gateway.MQTT_CLIENT_USERNAME", hasText(o.getUsername()) ? o.getUsername().trim() : null);
        putIfNotNull(updates, "iot_gateway.MQTT_CLIENT_PASSWORD", hasText(o.getPassword()) ? o.getPassword() : null);

        if (updates.isEmpty()) {
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("PROJECT_ID", projectId(kepware.get(path)));
        body.putAll(updates);
        kepware.put(path, json(body));
    }

    @SuppressWarnings("unchecked")
    public Optional<Map<String, Object>> findIotItemByServerTag(String clientName, String serverTag) {
        try {
            Object response = kepware.get(mqttClientPath(clientName) + "/iot_items");
            if (response instanceof List<?> items) {
                for (Object entry : items) {
                    if (entry instanceof Map<?, ?> map) {
                        Object itemTag = map.get("iot_gateway.IOT_ITEM_SERVER_TAG");
                        if (itemTag != null && serverTag.equalsIgnoreCase(String.valueOf(itemTag).trim())) {
                            return Optional.of((Map<String, Object>) map);
                        }
                    }
                }
            }
            return Optional.empty();
        } catch (KepwareApiException ex) {
            if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                return Optional.empty();
            }
            throw ex;
        }
    }

    public void upsertIotItem(
            String clientName,
            String safeSeries,
            String serverTag,
            String fallbackItemSuffix) {

        Optional<Map<String, Object>> existingOpt = findIotItemByServerTag(clientName, serverTag);
        if (existingOpt.isPresent()) {
            Map<String, Object> existing = existingOpt.get();
            Object rawName = existing.get("common.ALLTYPES_NAME");
            if (rawName != null && hasText(String.valueOf(rawName))) {
                String actualName = String.valueOf(rawName);
                String itemUrl = iotItemPath(clientName, actualName);
                Map<String, Object> body = new HashMap<>();
                body.put("PROJECT_ID", projectId(existing));
                body.put("iot_gateway.IOT_ITEM_SERVER_TAG", serverTag);
                body.put("iot_gateway.IOT_ITEM_ENABLED", true);
                kepware.put(itemUrl, json(body));
                return;
            }
        }

        CreateMqttIotItemRequest item = new CreateMqttIotItemRequest();
        item.setName(safeSeries + "_" + fallbackItemSuffix);
        item.setTagPath(serverTag);
        kepware.post(mqttClientPath(clientName) + "/iot_items", json(item));
    }

    public void deleteIotItemByServerTag(String clientName, String serverTag) {
        findIotItemByServerTag(clientName, serverTag).ifPresent(existing -> {
            Object rawName = existing.get("common.ALLTYPES_NAME");
            if (rawName != null && hasText(String.valueOf(rawName))) {
                kepware.delete(iotItemPath(clientName, String.valueOf(rawName)));
            }
        });
    }

    public void deleteMqttClientIfExists(String clientName) {
        String path = mqttClientPath(clientName);
        if (exists(path)) {
            kepware.delete(path);
        }
    }

    private String json(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value);
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
