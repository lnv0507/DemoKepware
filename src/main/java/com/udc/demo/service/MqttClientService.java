package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.dto.CreateMqttClientRequest;
import com.udc.demo.dto.CreateMqttIotItemRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class MqttClientService {

    private static final String MQTT_CLIENTS_PATH = "/config/v1/project/_iot_gateway/mqtt_clients";

    private final KepwareConfigClient kepwareConfigClient;
    private final ObjectMapper objectMapper;

    public Object createMqttClient(
            CreateMqttClientRequest request) {
        String body = objectMapper.writeValueAsString(request);

        return kepwareConfigClient.post(
                MQTT_CLIENTS_PATH,
                body);
    }

    public Object getMqttClients() {
        return kepwareConfigClient.get(
                MQTT_CLIENTS_PATH);
    }

    public Object getMqttClient(String clientName) {
        String path = MQTT_CLIENTS_PATH
                + "/"
                + encode(clientName);

        return kepwareConfigClient.get(path);
    }

    public void deleteMqttClient(String clientName) {
        String path = MQTT_CLIENTS_PATH
                + "/"
                + encode(clientName);

        kepwareConfigClient.delete(path);
    }

    public Object createIotItem(
            String clientName,
            CreateMqttIotItemRequest request) {

        String path = MQTT_CLIENTS_PATH
                + "/"
                + encode(clientName)
                + "/iot_items";
        String body = objectMapper.writeValueAsString(request);

        return kepwareConfigClient.post(
                path,
                body);
    }

    public Object getIotItems(String clientName) {
        String path = MQTT_CLIENTS_PATH
                + "/"
                + encode(clientName)
                + "/iot_items";

        return kepwareConfigClient.get(path);
    }

    private String encode(String value) {
        return UriUtils.encodePathSegment(
                value,
                StandardCharsets.UTF_8);
    }

    public Object createCycleClient(
            String clientName,
            String brokerUrl,
            String topic,
            Long rateMs) {

        CreateMqttClientRequest request =
                new CreateMqttClientRequest();

        request.setName(clientName);
        request.setBrokerUrl(brokerUrl);
        request.setTopic(topic);

        request.setPublishType(0);
        request.setRateMs(rateMs);

        return createMqttClient(request);
    }

    public Object createOnChangeClient(
            String clientName,
            String brokerUrl,
            String topic) {

        CreateMqttClientRequest request =
                new CreateMqttClientRequest();

        request.setName(clientName);
        request.setBrokerUrl(brokerUrl);
        request.setTopic(topic);

        request.setPublishType(1);

        return createMqttClient(request);
    }
}