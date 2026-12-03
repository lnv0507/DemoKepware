package com.udc.demo.service;

import com.udc.demo.cache.CacheNames;
import com.udc.demo.dto.CreateDeviceRequest;
import com.udc.demo.dto.DeviceResponse;
import com.udc.demo.dto.UpdateDeviceRequest;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.exception.HandleError;
import com.udc.demo.repository.DeviceRepository;
import com.udc.demo.repository.SignalMasterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;
import com.udc.demo.dto.CreateSignalRequest;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private static final String CHANNELS_PATH = "/config/v1/project/channels";

    private static final String NAME = "common.ALLTYPES_NAME";
    private static final String DESCRIPTION = "common.ALLTYPES_DESCRIPTION";
    private static final String DRIVER = "servermain.MULTIPLE_TYPES_DEVICE_DRIVER";
    private static final String MODEL = "servermain.DEVICE_MODEL";
    private static final String DEVICE_ID = "servermain.DEVICE_ID_STRING";
    private static final String SCAN_RATE = "servermain.DEVICE_SCAN_MODE_RATE_MS";
    private static final String CONNECTION_TIMEOUT = "servermain.DEVICE_CONNECTION_TIMEOUT_SECONDS";
    private static final String REQUEST_TIMEOUT = "servermain.DEVICE_REQUEST_TIMEOUT_MILLISECONDS";
    private static final String RETRY_ATTEMPTS = "servermain.DEVICE_RETRY_ATTEMPTS";
    private static final String TAGS = "tags";

    private final RestClient kepwareRestClient;
    private final ObjectMapper objectMapper;
    private final HandleError handleError;
    private final DeviceRepository deviceRepository;
    private final SignalService signalService;
    private final SignalMasterRepository signalMasterRepository;

    /** Reads master data from PostgreSQL. */
    @Transactional(readOnly = true)
    @Cacheable(
            cacheNames = CacheNames.DEVICES,
            key = "T(com.udc.demo.cache.CacheKeys)"
                    + ".device(#channelName, #deviceName)",
            sync = true)
    public List<DeviceResponse> getDevices(String channelName) {
        return deviceRepository.findByChannelNameOrderByNameAsc(channelName)
                .stream().map(this::toResponse).toList();
    }

    /** Reads master data from PostgreSQL. */
    @Transactional(readOnly = true)
    public DeviceResponse getDevice(String channelName, String deviceName) {
        return toResponse(findDevice(channelName, deviceName));
    }

    /**
     * Creates in Kepware first, then saves synchronized master data in PostgreSQL.
     * A remote Kepware call cannot be rolled back by a PostgreSQL transaction.
     */
    @Transactional
    @Cacheable(
            cacheNames = CacheNames.DEVICE_LIST,
            key = "T(com.udc.demo.cache.CacheKeys)"
                    + ".channel(#channelName)",
            sync = true)
    public DeviceResponse createDevice(
            String channelName,
            CreateDeviceRequest request) throws Exception {

        if (deviceRepository.existsByChannelNameAndName(channelName, request.getName())) {
            throw new IllegalArgumentException(
                    "Device already exists in database: " + channelName + "/" + request.getName());
        }

        String body = objectMapper.writeValueAsString(request);
        System.out.println(">>> JSON SENT TO KEPWARE: " + body);


        Object kepwareResponse = kepwareRestClient.post()
                .uri(uriBuilder -> uriBuilder.path(CHANNELS_PATH)
                        .pathSegment(channelName)
                        .pathSegment("devices")
                        .build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .body(Object.class);

        DeviceEntity entity = new DeviceEntity();
        entity.setChannelName(channelName);
        entity.setName(request.getName());
        entity.setDescription(request.getDescription());
        entity.setDriver(request.getDriver());
        entity.setModel(request.getModel());
        entity.setDeviceIdString(request.getDeviceIdString());
        entity.setScanRateMs(request.getScanRateMs());
        entity.setConnectionTimeoutSeconds(request.getConnectionTimeoutSeconds());
        entity.setRequestTimeoutMilliseconds(request.getRequestTimeoutMilliseconds());
        entity.setRetryAttempts(request.getRetryAttempts());
        entity.setKepwareProjectId(extractProjectId(kepwareResponse));
        entity.setSyncStatus("SYNCED");
        entity.setSyncError(null);

        DeviceEntity savedDevice = deviceRepository.save(entity);

        if (request.getTags() != null) {
            for (CreateSignalRequest tagReq : request.getTags()) {
                SignalMasterEntity signal = new SignalMasterEntity();
                signal.setSignalName(tagReq.getName());
                signal.setTagPath(channelName + "." + request.getName() + "." + tagReq.getName());
                signal.setDescription(tagReq.getDescription() != null ? tagReq.getDescription() : "");
                signal.setTagAddress(tagReq.getAddress());
                signal.setKepwareDataType(tagReq.getDataType());
                signal.setDataType(String.valueOf(tagReq.getDataType())); // VD: 8 -> "FLOAT"
                signal.setReadWriteAccess(tagReq.getReadWriteAccess() != null ? tagReq.getReadWriteAccess() : 0);
                signal.setScanRateMilliseconds(tagReq.getScanRateMilliseconds() != null ? tagReq.getScanRateMilliseconds() : 1000);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");

                entity.addSignal(signal);
            }
        }

        return toResponse(savedDevice);
    }

    @Transactional
    public DeviceResponse updateDevice(
            String channelName,
            String deviceName,
            UpdateDeviceRequest request) throws Exception {

        if (request == null || request.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one device property is required");
        }

        DeviceEntity entity =
                findDevice(channelName, deviceName);

        Object existingKepwareDevice =
                getDeviceFromKepware(
                        channelName,
                        deviceName);

        @SuppressWarnings("unchecked")
        Map<String, Object> existingMap =
                (Map<String, Object>) existingKepwareDevice;

        Object projectId =
                existingMap.get("PROJECT_ID");

        if (projectId == null) {
            throw new IllegalStateException(
                    "PROJECT_ID was not returned by Kepware");
        }

        // Lấy tags ra trước khi gửi sang Kepware
        Object tagsObj =
                request.getProperties().remove("tags");

        Map<String, Object> kepwareBody =
                new HashMap<>();

        kepwareBody.put("PROJECT_ID", projectId);
        kepwareBody.putAll(request.getProperties());

        // Chỉ update Device properties nếu có
        if (kepwareBody.size() > 1) {

            Object kepwareResponse =
                    kepwareRestClient.put()
                            .uri(uriBuilder -> uriBuilder
                                    .path(CHANNELS_PATH)
                                    .pathSegment(channelName)
                                    .pathSegment("devices")
                                    .pathSegment(deviceName)
                                    .build())
                            .body(objectMapper.writeValueAsString(
                                    kepwareBody))
                            .retrieve()
                            .onStatus(
                                    HttpStatusCode::isError,
                                    handleError::handleError)
                            .body(Object.class);

            applyDatabaseProperties(
                    entity,
                    request.getProperties());

            entity.setKepwareProjectId(
                    String.valueOf(projectId));

            entity.setSyncStatus("SYNCED");
            entity.setSyncError(null);

            if (kepwareResponse != null) {

                String responseProjectId =
                        extractProjectId(kepwareResponse);

                if (responseProjectId != null) {
                    entity.setKepwareProjectId(
                            responseProjectId);
                }
            }
        }

        // Process Tags
        if (tagsObj instanceof List<?> tagsList) {

            for (Object item : tagsList) {

                if (!(item instanceof Map<?, ?> rawMap)) {
                    continue;
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> tagMap =
                        (Map<String, Object>) rawMap;

                String tagName =
                        String.valueOf(
                                tagMap.get(
                                        "common.ALLTYPES_NAME"));

                String description =
                        String.valueOf(
                                tagMap.getOrDefault(
                                        "common.ALLTYPES_DESCRIPTION",
                                        ""));

                String address =
                        String.valueOf(
                                tagMap.get(
                                        "servermain.TAG_ADDRESS"));

                Integer dataType =
                        tagMap.get(
                                "servermain.TAG_DATA_TYPE") != null
                                ? Integer.valueOf(
                                tagMap.get(
                                                "servermain.TAG_DATA_TYPE")
                                        .toString())
                                : -1;

                CreateSignalRequest signal =
                        new CreateSignalRequest();

                signal.setName(tagName);
                signal.setDescription(description);
                signal.setAddress(address);
                signal.setDataType(dataType);

                String tagPath =
                        channelName
                                + "."
                                + entity.getName()
                                + "."
                                + tagName;

                // Nếu đã tồn tại SignalMaster thì bỏ qua
                boolean exists =
                        signalMasterRepository
                                .findByTagPath(tagPath)
                                .isPresent();

                if (!exists) {

                    signalService.createSignalAndMaster(
                            entity,
                            signal);
                }
            }
        }

        return toResponse(
                deviceRepository.save(entity));
    }

    @Transactional
    public void deleteDevice(String channelName, String deviceName) {
        DeviceEntity entity = findDevice(channelName, deviceName);

        kepwareRestClient.delete()
                .uri(uriBuilder -> uriBuilder.path(CHANNELS_PATH)
                        .pathSegment(channelName)
                        .pathSegment("devices")
                        .pathSegment(deviceName)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .toBodilessEntity();
        signalMasterRepository.deleteAll(
                signalMasterRepository
                        .findByDeviceId(entity.getId()));

        deviceRepository.delete(entity);
    }

    private Object getDeviceFromKepware(String channelName, String deviceName) {
        return kepwareRestClient.get()
                .uri(uriBuilder -> uriBuilder.path(CHANNELS_PATH)
                        .pathSegment(channelName)
                        .pathSegment("devices")
                        .pathSegment(deviceName)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, handleError::handleError)
                .body(Object.class);
    }

    private DeviceEntity findDevice(String channelName, String deviceName) {
        return deviceRepository.findByChannelNameAndName(channelName, deviceName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Device not found in database: " + channelName + "/" + deviceName));
    }

    private void applyDatabaseProperties(DeviceEntity entity, Map<String, Object> properties) {
        properties.forEach((key, value) -> {
            switch (key) {
                case NAME -> entity.setName(asString(value));
                case DESCRIPTION -> entity.setDescription(asString(value));
                case DRIVER -> entity.setDriver(asString(value));
                case MODEL -> entity.setModel(asInteger(value));
                case DEVICE_ID -> entity.setDeviceIdString(asString(value));
                case SCAN_RATE -> entity.setScanRateMs(asInteger(value));
                case CONNECTION_TIMEOUT -> entity.setConnectionTimeoutSeconds(asInteger(value));
                case REQUEST_TIMEOUT -> entity.setRequestTimeoutMilliseconds(asInteger(value));
                case RETRY_ATTEMPTS -> entity.setRetryAttempts(asInteger(value));
                case TAGS -> entity.setSignals((List<SignalMasterEntity>) value);
                case "PROJECT_ID" -> throw new IllegalArgumentException("PROJECT_ID cannot be updated");
                default -> throw new IllegalArgumentException(
                        "Property is not supported for database synchronization: " + key);
            }
        });
    }

    private String extractProjectId(Object response) {
        if (response instanceof Map<?, ?> map && map.get("PROJECT_ID") != null) {
            return String.valueOf(map.get("PROJECT_ID"));
        }
        return null;
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Integer asInteger(Object value) {
        if (value instanceof Number number)
            return number.intValue();
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Expected integer but received: " + value);
        }
    }

    private DeviceResponse toResponse(DeviceEntity entity) {
        return new DeviceResponse(
                entity.getId(), entity.getChannelName(), entity.getName(),
                entity.getDescription(), entity.getDriver(), entity.getModel(),
                entity.getDeviceIdString(), entity.getScanRateMs(),
                entity.getConnectionTimeoutSeconds(),
                entity.getRequestTimeoutMilliseconds(), entity.getRetryAttempts(),
                entity.getKepwareProjectId(), entity.getSyncStatus(),
                entity.getSyncError(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
