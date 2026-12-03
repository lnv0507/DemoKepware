package com.udc.demo.service;

import com.udc.demo.dto.CreateSignalRequest;
import com.udc.demo.dto.UpdateKepwareResourceRequest;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.exception.HandleError;
import com.udc.demo.repository.SignalMasterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class SignalService {

    private static final String CHANNELS_PATH = "/config/v1/project/channels";

    private static final Set<String> READ_ONLY_PROPERTIES = Set.of("PROJECT_ID");

    private final HandleError handleError;

    private final RestClient kepwareRestClient;
    private final ObjectMapper objectMapper;
    private final SignalMasterRepository signalMasterRepository;

    public Object getSignals(
            String channelName,
            String deviceName,
            String groupName) {

        return kepwareRestClient.get()
                .uri(buildSignalsUri(
                        channelName,
                        deviceName,
                        groupName,
                        null))
                .retrieve()
                .onStatus(
                        HttpStatusCode::isError,
                        handleError::handleError)
                .body(Object.class);
    }

    public Object getSignal(
            String channelName,
            String deviceName,
            String groupName,
            String signalName) {

        return kepwareRestClient.get()
                .uri(buildSignalsUri(
                        channelName,
                        deviceName,
                        groupName,
                        signalName))
                .retrieve()
                .onStatus(
                        HttpStatusCode::isError,
                        handleError::handleError)
                .body(Object.class);
    }

    public Object createSignal(
            String channelName,
            String deviceName,
            String groupName,
            CreateSignalRequest request) {

        String body = objectMapper.writeValueAsString(request);

        return kepwareRestClient.post()
                .uri(buildSignalsUri(
                        channelName,
                        deviceName,
                        null,
                        null))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(
                        HttpStatusCode::isError,
                        handleError::handleError)
                .body(Object.class);
    }

    @Transactional
    public void createSignalAndMaster(
            DeviceEntity device,
            CreateSignalRequest request) {

        createSignal(
                device.getChannelName(),
                device.getName(),
                null,
                request);

        String tagPath = device.getChannelName()
                + "."
                + device.getName()
                + "."
                + request.getName();

        if (signalMasterRepository
                .findByTagPath(tagPath)
                .isPresent()) {
            return;
        }

        SignalMasterEntity signal = new SignalMasterEntity();

        signal.setDevice(device);

        signal.setSignalName(
                request.getName());

        signal.setTagPath(tagPath);

        signal.setEnabled(true);

        signal.setDataType(
                String.valueOf(
                        request.getDataType()));

        signalMasterRepository.save(signal);
    }

    public Object updateSignal(
            String channelName,
            String deviceName,
            String groupName,
            String signalName,
            UpdateKepwareResourceRequest request) {

        validateUpdateRequest(request);

        Object existing = getSignal(
                channelName,
                deviceName,
                groupName,
                signalName);

        @SuppressWarnings("unchecked")
        Map<String, Object> channel = (Map<String, Object>) existing;
        Object projectId = channel.get("PROJECT_ID");

        if (projectId == null) {
            throw new IllegalStateException(
                    "PROJECT_ID was not returned by Kepware");
        }

        Map<String, Object> body = new HashMap<>();
        body.put("PROJECT_ID", projectId);
        body.putAll(request.getProperties());

        return kepwareRestClient.put()
                .uri(buildSignalsUri(
                        channelName,
                        deviceName,
                        groupName,
                        signalName))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(
                        HttpStatusCode::isError,
                        handleError::handleError)
                .body(Object.class);
    }

    public void deleteSignal(
            String channelName,
            String deviceName,
            String groupName,
            String signalName) {

        kepwareRestClient.delete()
                .uri(buildSignalsUri(
                        channelName,
                        deviceName,
                        groupName,
                        signalName))
                .retrieve()
                .onStatus(
                        HttpStatusCode::isError,
                        handleError::handleError)
                .toBodilessEntity();
    }


    private Function<UriBuilder, URI> buildSignalsUri(
            String channelName,
            String deviceName,
            String groupName,
            String signalName) {

        return uriBuilder -> {
            UriBuilder builder = uriBuilder
                    .path(CHANNELS_PATH)
                    .pathSegment(channelName)
                    .pathSegment("devices")
                    .pathSegment(deviceName);

            if (StringUtils.hasText(groupName)) {
                builder = builder
                        .pathSegment("tag_groups")
                        .pathSegment(groupName);
            }

            builder = builder.pathSegment("tags");

            if (StringUtils.hasText(signalName)) {
                builder = builder.pathSegment(signalName);
            }

            return builder.build();
        };
    }

    private void validateUpdateRequest(
            UpdateKepwareResourceRequest request) {

        if (request == null || request.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one signal property is required");
        }

        request.getProperties()
                .keySet()
                .stream()
                .filter(READ_ONLY_PROPERTIES::contains)
                .findFirst()
                .ifPresent(property -> {
                    throw new IllegalArgumentException(
                            property + " cannot be updated");
                });
    }

}