package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.dto.AssetDTO;
import com.udc.demo.dto.DeviceResponse;
import com.udc.demo.dto.SignalGroupDTO;
import com.udc.demo.entity.ChannelEntity;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalGroupEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.exception.KepwareApiException;
import com.udc.demo.repository.ChannelRepository;
import com.udc.demo.repository.DeviceRepository;
import com.udc.demo.repository.SignalGroupRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Single provisioning service driven by machine {@code seriesNumber}:
 * creates/updates Channel, Device, Tags, Signal Groups and Kepware IoT Gateway
 * MQTT client/items in both Kepware and PostgreSQL.
 */
@Service
@RequiredArgsConstructor
public class AssetService {

    private static final Logger log = LoggerFactory.getLogger(AssetService.class);

    private static final String CHANNELS_PATH = "/config/v1/project/channels";
    private static final String DEFAULT_DRIVER = "Modbus TCP/IP Ethernet";

    private final KepwareConfigClient kepware;
    private final ObjectMapper objectMapper;
    private final ChannelRepository channelRepository;
    private final DeviceRepository deviceRepository;
    private final SignalGroupRepository signalGroupRepository;
    private final SignalGroupService signalGroupService;
    private final KepwareMqttSyncHelper mqttSync;

    @Transactional
    public DeviceResponse registerAsset(AssetDTO dto) {
        if (dto == null || !hasText(dto.getSeriesNumber())) {
            throw new IllegalArgumentException("seriesNumber is required");
        }

        String normalizedSeries = dto.getSeriesNumber().trim();
        String safeSeries = mqttSync.sanitizeIdentifier(normalizedSeries);

        if (deviceRepository.existsBySeriesNumber(normalizedSeries)) {
            throw new IllegalArgumentException("Asset already exists with seriesNumber: " + normalizedSeries);
        }

        String channelName = hasText(dto.getChannelName())
                ? dto.getChannelName().trim()
                : generateChannelName(safeSeries);
        String deviceName = hasText(dto.getDeviceName())
                ? dto.getDeviceName().trim()
                : "DEV_" + safeSeries;

        if (deviceRepository.existsByChannelNameAndName(channelName, deviceName)) {
            throw new IllegalArgumentException(
                    "Device already exists: " + channelName + "/" + deviceName);
        }

        String driver = hasText(dto.getDriver()) ? dto.getDriver().trim() : DEFAULT_DRIVER;
        String deviceIdString = resolveDeviceIdString(dto);
        List<ResolvedTag> resolvedTags = resolveCreateTags(dto.getTags(), safeSeries);

        String mqttClient = mqttSync.mqttClientName(safeSeries);
        boolean createdChannelInKepware = false;
        boolean createdDeviceInKepware = false;
        boolean createdMqttInKepware = false;

        try {
            createdChannelInKepware = ensureChannel(
                    channelName,
                    orEmpty(dto.getChannelDescription()),
                    driver);

            Object deviceResponse = kepware.post(
                    deviceCollectionPath(channelName),
                    json(deviceCreateBody(deviceName, driver, deviceIdString, dto)));
            createdDeviceInKepware = true;

            DeviceEntity device = toDeviceEntity(
                    normalizedSeries, channelName, deviceName, driver, deviceIdString, dto, deviceResponse);

            for (ResolvedTag resolved : resolvedTags) {
                kepware.post(
                        deviceTagsPath(channelName, deviceName),
                        json(tagCreateBody(resolved.name(), resolved.tag())));
                device.addSignal(toNewSignal(channelName, deviceName, resolved.name(), resolved.tag()));
            }

            createdMqttInKepware = mqttSync.ensureMqttClient(mqttClient, safeSeries, dto.getMqtt());

            for (ResolvedTag resolved : resolvedTags) {
                String serverTag = tagPath(channelName, deviceName, resolved.name());
                mqttSync.upsertIotItem(mqttClient, safeSeries, serverTag, resolved.name());
            }

            DeviceEntity savedDevice = deviceRepository.save(device);

            if (dto.getGroups() != null) {
                for (SignalGroupDTO groupDto : dto.getGroups()) {
                    signalGroupService.createGroupForDevice(savedDevice, groupDto);
                }
            }

            return toResponse(savedDevice);
        } catch (RuntimeException ex) {
            log.error("Asset provisioning failed for seriesNumber={}, rolling back Kepware resources",
                    normalizedSeries, ex);
            if (createdMqttInKepware) {
                mqttSync.quietDelete(mqttSync.mqttClientPath(mqttClient));
            }
            if (createdDeviceInKepware) {
                mqttSync.quietDelete(devicePath(channelName, deviceName));
            }
            if (createdChannelInKepware) {
                mqttSync.quietDelete(channelPath(channelName));
            }
            throw ex;
        }
    }

    @Transactional
    public DeviceResponse updateAsset(String seriesNumber, AssetDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        String effectiveSeries = hasText(seriesNumber)
                ? seriesNumber.trim()
                : (hasText(dto.getSeriesNumber()) ? dto.getSeriesNumber().trim() : null);

        if (!hasText(effectiveSeries)) {
            throw new IllegalArgumentException("seriesNumber is required");
        }

        DeviceEntity device = deviceRepository.findBySeriesNumber(effectiveSeries)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Asset not found with seriesNumber: " + effectiveSeries));

        String safeSeries = mqttSync.sanitizeIdentifier(effectiveSeries);
        String channelName = device.getChannelName();
        String deviceName = device.getName();
        String mqttClient = mqttSync.mqttClientName(safeSeries);

        updateDevicePropertiesIfPresent(device, channelName, deviceName, dto);

        if (!mqttSync.exists(mqttSync.mqttClientPath(mqttClient))) {
            mqttSync.ensureMqttClient(mqttClient, safeSeries, dto.getMqtt());
        } else if (dto.getMqtt() != null) {
            mqttSync.updateMqttClient(mqttClient, dto.getMqtt());
        }

        if (dto.getRemoveTags() != null) {
            for (String rawName : dto.getRemoveTags()) {
                if (!hasText(rawName)) {
                    continue;
                }
                removeTagAndIotItem(device, channelName, deviceName, mqttClient, rawName.trim());
            }
        }

        if (dto.getTags() != null && !dto.getTags().isEmpty()) {
            List<ResolvedUpdateTag> updateTags = resolveUpdateTags(dto.getTags());
            for (ResolvedUpdateTag item : updateTags) {
                upsertTagAndIotItem(device, safeSeries, channelName, deviceName, mqttClient, item);
            }
        }

        if (dto.getRemoveGroups() != null) {
            for (String rawGroup : dto.getRemoveGroups()) {
                if (hasText(rawGroup)) {
                    signalGroupService.deleteGroupForDevice(device, rawGroup.trim());
                }
            }
        }

        if (dto.getGroups() != null) {
            for (SignalGroupDTO groupDto : dto.getGroups()) {
                String lookupGroup = hasText(groupDto.getOldGroupName())
                        ? groupDto.getOldGroupName().trim()
                        : (hasText(groupDto.getGroupName()) ? groupDto.getGroupName().trim() : null);
                if (lookupGroup != null
                        && signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), lookupGroup)) {
                    signalGroupService.updateGroupForDevice(device, lookupGroup, groupDto);
                } else {
                    signalGroupService.createGroupForDevice(device, groupDto);
                }
            }
        }

        return toResponse(deviceRepository.save(device));
    }

    @Transactional(readOnly = true)
    public DeviceResponse getAsset(String seriesNumber) {
        DeviceEntity device = findBySeriesNumber(seriesNumber);
        return toResponse(device);
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> listAssets(String channelName) {
        List<DeviceEntity> devices = hasText(channelName)
                ? deviceRepository.findByChannelNameOrderByNameAsc(channelName.trim())
                : deviceRepository.findAllByOrderByCreatedAtDesc();
        return devices.stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteAsset(String seriesNumber) {
        DeviceEntity device = findBySeriesNumber(seriesNumber);
        String channelName = device.getChannelName();
        String safeSeries = mqttSync.sanitizeIdentifier(device.getSeriesNumber());
        String mqttClient = mqttSync.mqttClientName(safeSeries);

        if (device.getId() != null) {
            List<SignalGroupEntity> groups = signalGroupRepository.findByDeviceId(device.getId());
            for (SignalGroupEntity group : groups) {
                signalGroupService.deleteGroupForDevice(device, group.getGroupName());
            }
        }

        mqttSync.deleteMqttClientIfExists(mqttClient);
        if (mqttSync.exists(devicePath(channelName, device.getName()))) {
            kepware.delete(devicePath(channelName, device.getName()));
        }
        deviceRepository.delete(device);
        deviceRepository.flush();

        if (!deviceRepository.existsByChannelName(channelName) && isKepwareChannelEmpty(channelName)) {
            if (mqttSync.exists(channelPath(channelName))) {
                kepware.delete(channelPath(channelName));
            }
            channelRepository.findByName(channelName).ifPresent(channelRepository::delete);
        }
    }

    private boolean isKepwareChannelEmpty(String channelName) {
        try {
            Object devices = kepware.get(deviceCollectionPath(channelName));
            return devices instanceof List<?> list && list.isEmpty();
        } catch (KepwareApiException ex) {
            if (ex.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                return true;
            }
            throw ex;
        }
    }

    // --------------------------------------------------------------- channel

    private boolean ensureChannel(String channelName, String description, String driver) {
        String path = channelPath(channelName);
        ChannelEntity entity = channelRepository.findByName(channelName).orElse(null);
        boolean inKepware = mqttSync.exists(path);
        boolean createdInKepware = false;

        Object response = null;
        if (!inKepware) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("common.ALLTYPES_NAME", channelName);
            body.put("common.ALLTYPES_DESCRIPTION", description);
            body.put("servermain.MULTIPLE_TYPES_DEVICE_DRIVER", driver);
            response = kepware.post(CHANNELS_PATH, json(body));
            createdInKepware = true;
        }

        if (entity == null) {
            ChannelEntity newChannel = new ChannelEntity();
            newChannel.setName(channelName);
            newChannel.setDescription(description);
            newChannel.setDriver(driver);
            newChannel.setKepwareProjectId(
                    mqttSync.projectIdOrNull(response != null ? response : kepware.get(path)));
            newChannel.setSyncStatus("SYNCED");
            channelRepository.save(newChannel);
        }

        return createdInKepware;
    }

    private String generateChannelName(String safeSeries) {
        for (int i = 0; i < 20; i++) {
            int suffix = ThreadLocalRandom.current().nextInt(1000, 10_000);
            String candidate = "CH_" + safeSeries + "_" + suffix;
            if (!channelRepository.existsByName(candidate) && !mqttSync.exists(channelPath(candidate))) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique channel name for series: " + safeSeries);
    }

    // ---------------------------------------------------------------- device

    private void updateDevicePropertiesIfPresent(
            DeviceEntity device,
            String channelName,
            String deviceName,
            AssetDTO dto) {

        Map<String, Object> updates = new LinkedHashMap<>();
        if (dto.getDescription() != null) {
            updates.put("common.ALLTYPES_DESCRIPTION", dto.getDescription());
        }
        String updatedDeviceId = resolveOptionalDeviceIdString(dto);
        if (updatedDeviceId != null) {
            updates.put("servermain.DEVICE_ID_STRING", updatedDeviceId);
        }
        if (dto.getModel() != null) {
            updates.put("servermain.DEVICE_MODEL", dto.getModel());
        }
        if (dto.getScanRateMs() != null) {
            updates.put("servermain.DEVICE_SCAN_MODE_RATE_MS", dto.getScanRateMs());
        }
        if (dto.getConnectionTimeoutSeconds() != null) {
            updates.put("servermain.DEVICE_CONNECTION_TIMEOUT_SECONDS", dto.getConnectionTimeoutSeconds());
        }
        if (dto.getRequestTimeoutMilliseconds() != null) {
            updates.put("servermain.DEVICE_REQUEST_TIMEOUT_MILLISECONDS", dto.getRequestTimeoutMilliseconds());
        }
        if (dto.getRetryAttempts() != null) {
            updates.put("servermain.DEVICE_RETRY_ATTEMPTS", dto.getRetryAttempts());
        }

        if (updates.isEmpty()) {
            return;
        }

        String path = devicePath(channelName, deviceName);
        Object existing = kepware.get(path);
        Object projectId = mqttSync.projectId(existing);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("PROJECT_ID", projectId);
        body.putAll(updates);

        Object putResp = kepware.put(path, json(body));
        String updatedProjectId = mqttSync.projectIdOrNull(putResp);
        device.setKepwareProjectId(updatedProjectId != null ? updatedProjectId : String.valueOf(projectId));

        if (dto.getDescription() != null) {
            device.setDescription(dto.getDescription());
        }
        if (updatedDeviceId != null) {
            device.setDeviceIdString(updatedDeviceId);
        }
        if (dto.getModel() != null) {
            device.setModel(dto.getModel());
        }
        if (dto.getScanRateMs() != null) {
            device.setScanRateMs(dto.getScanRateMs());
        }
        if (dto.getConnectionTimeoutSeconds() != null) {
            device.setConnectionTimeoutSeconds(dto.getConnectionTimeoutSeconds());
        }
        if (dto.getRequestTimeoutMilliseconds() != null) {
            device.setRequestTimeoutMilliseconds(dto.getRequestTimeoutMilliseconds());
        }
        if (dto.getRetryAttempts() != null) {
            device.setRetryAttempts(dto.getRetryAttempts());
        }
        device.setSyncStatus("SYNCED");
        device.setSyncError(null);
    }

    // ------------------------------------------------------------------ tags

    private void removeTagAndIotItem(
            DeviceEntity device,
            String channelName,
            String deviceName,
            String mqttClient,
            String tagName) {

        String kepwareTagUrl = tagPathUrl(channelName, deviceName, tagName);
        if (mqttSync.exists(kepwareTagUrl)) {
            kepware.delete(kepwareTagUrl);
        }

        mqttSync.deleteIotItemByServerTag(mqttClient, tagPath(channelName, deviceName, tagName));

        String fullTagPath = tagPath(channelName, deviceName, tagName);
        device.getSignals().stream()
                .filter(s -> fullTagPath.equals(s.getTagPath()))
                .findFirst()
                .ifPresent(signal -> {
                    signal.setEnabled(false);
                    signal.setSyncStatus("DELETED");
                    signal.setSyncError(null);
                });
    }

    private void upsertTagAndIotItem(
            DeviceEntity device,
            String safeSeries,
            String channelName,
            String deviceName,
            String mqttClient,
            ResolvedUpdateTag resolved) {

        String lookupName = resolved.lookupName();
        String newName = resolved.newName();
        AssetDTO.TagDTO tag = resolved.tag();

        String lookupTagPath = tagPath(channelName, deviceName, lookupName);
        String newTagPath = tagPath(channelName, deviceName, newName);
        boolean isRename = !lookupName.equals(newName);

        SignalMasterEntity signal = device.getSignals().stream()
                .filter(s -> lookupTagPath.equals(s.getTagPath()))
                .findFirst()
                .orElse(null);

        if (isRename) {
            SignalMasterEntity conflicting = device.getSignals().stream()
                    .filter(s -> newTagPath.equals(s.getTagPath()))
                    .findFirst()
                    .orElse(null);
            if (conflicting != null) {
                if (conflicting.isEnabled()) {
                    throw new IllegalArgumentException("Target tag name already exists: " + newName);
                }
                device.getSignals().remove(conflicting);
            }
        }

        String lookupKepwareUrl = tagPathUrl(channelName, deviceName, lookupName);
        if (mqttSync.exists(lookupKepwareUrl)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("PROJECT_ID", mqttSync.projectId(kepware.get(lookupKepwareUrl)));
            if (isRename) {
                body.put("common.ALLTYPES_NAME", newName);
            }
            putIfNotNull(body, "common.ALLTYPES_DESCRIPTION", tag.getDescription());
            putIfNotNull(body, "servermain.TAG_ADDRESS", tag.getAddress());
            putIfNotNull(body, "servermain.TAG_DATA_TYPE", tag.getDataType());
            putIfNotNull(body, "servermain.TAG_READ_WRITE_ACCESS", tag.getReadWriteAccess());
            putIfNotNull(body, "servermain.TAG_SCAN_RATE_MILLISECONDS", tag.getScanRateMilliseconds());

            if (body.size() > 1) {
                kepware.put(lookupKepwareUrl, json(body));
            }

            if (signal == null) {
                signal = toNewSignal(channelName, deviceName, newName, tag);
                device.addSignal(signal);
            } else {
                signal.setSignalName(newName);
                signal.setTagPath(newTagPath);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");
                signal.setSyncError(null);
                applyNonNullTagFields(signal, tag);
            }
        } else {
            if (!hasText(tag.getAddress())) {
                throw new IllegalArgumentException("Tag address is required for new tag: " + newName);
            }
            kepware.post(deviceTagsPath(channelName, deviceName), json(tagCreateBody(newName, tag)));

            if (signal == null) {
                signal = toNewSignal(channelName, deviceName, newName, tag);
                device.addSignal(signal);
            } else {
                signal.setSignalName(newName);
                signal.setTagPath(newTagPath);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");
                signal.setSyncError(null);
                applyTagWithCreateDefaults(signal, tag);
            }
        }

        if (isRename) {
            mqttSync.deleteIotItemByServerTag(mqttClient, lookupTagPath);
        }

        mqttSync.upsertIotItem(mqttClient, safeSeries, newTagPath, newName);
    }

    // --------------------------------------------------------------- helpers

    private DeviceEntity findBySeriesNumber(String seriesNumber) {
        if (!hasText(seriesNumber)) {
            throw new IllegalArgumentException("seriesNumber is required");
        }
        return deviceRepository.findBySeriesNumber(seriesNumber.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Asset not found with seriesNumber: " + seriesNumber.trim()));
    }

    private List<ResolvedTag> resolveCreateTags(List<AssetDTO.TagDTO> tags, String safeSeries) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        List<ResolvedTag> resolved = new ArrayList<>(tags.size());
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < tags.size(); i++) {
            AssetDTO.TagDTO tag = tags.get(i);
            if (!hasText(tag.getAddress())) {
                throw new IllegalArgumentException("Tag address is required at index " + i);
            }
            String tagName = hasText(tag.getName())
                    ? tag.getName().trim()
                    : "TAG_" + safeSeries + "_" + (i + 1);
            if (!seen.add(tagName)) {
                throw new IllegalArgumentException("Duplicate tag name: " + tagName);
            }
            resolved.add(new ResolvedTag(tagName, tag));
        }
        return resolved;
    }

    private List<ResolvedUpdateTag> resolveUpdateTags(List<AssetDTO.TagDTO> tags) {
        List<ResolvedUpdateTag> resolved = new ArrayList<>(tags.size());
        Set<String> seenNewNames = new HashSet<>();
        for (AssetDTO.TagDTO tag : tags) {
            if (!hasText(tag.getName()) && !hasText(tag.getOldName())) {
                throw new IllegalArgumentException("Tag name or oldName is required on update");
            }
            String lookupName = hasText(tag.getOldName()) ? tag.getOldName().trim() : tag.getName().trim();
            String newName = hasText(tag.getName()) ? tag.getName().trim() : lookupName;
            if (!seenNewNames.add(newName)) {
                throw new IllegalArgumentException("Duplicate target tag name: " + newName);
            }
            resolved.add(new ResolvedUpdateTag(lookupName, newName, tag));
        }
        return resolved;
    }

    private Map<String, Object> deviceCreateBody(
            String deviceName,
            String driver,
            String deviceIdString,
            AssetDTO dto) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("common.ALLTYPES_NAME", deviceName);
        body.put("common.ALLTYPES_DESCRIPTION", orEmpty(dto.getDescription()));
        body.put("servermain.MULTIPLE_TYPES_DEVICE_DRIVER", driver);
        body.put("servermain.DEVICE_MODEL", defaultInt(dto.getModel(), 0));
        body.put("servermain.DEVICE_ID_STRING", deviceIdString);
        body.put("servermain.DEVICE_SCAN_MODE_RATE_MS", defaultInt(dto.getScanRateMs(), 1000));
        body.put("servermain.DEVICE_CONNECTION_TIMEOUT_SECONDS", defaultInt(dto.getConnectionTimeoutSeconds(), 3));
        body.put("servermain.DEVICE_REQUEST_TIMEOUT_MILLISECONDS", defaultInt(dto.getRequestTimeoutMilliseconds(), 1000));
        body.put("servermain.DEVICE_RETRY_ATTEMPTS", defaultInt(dto.getRetryAttempts(), 3));
        return body;
    }

    private Map<String, Object> tagCreateBody(String tagName, AssetDTO.TagDTO tag) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("common.ALLTYPES_NAME", tagName);
        body.put("common.ALLTYPES_DESCRIPTION", orEmpty(tag.getDescription()));
        body.put("servermain.TAG_ADDRESS", tag.getAddress().trim());
        body.put("servermain.TAG_DATA_TYPE", defaultInt(tag.getDataType(), -1));
        body.put("servermain.TAG_READ_WRITE_ACCESS", defaultInt(tag.getReadWriteAccess(), 0));
        body.put("servermain.TAG_SCAN_RATE_MILLISECONDS", defaultInt(tag.getScanRateMilliseconds(), 1000));
        return body;
    }

    private DeviceEntity toDeviceEntity(
            String seriesNumber,
            String channelName,
            String deviceName,
            String driver,
            String deviceIdString,
            AssetDTO dto,
            Object kepwareResponse) {

        DeviceEntity entity = new DeviceEntity();
        entity.setSeriesNumber(seriesNumber);
        entity.setChannelName(channelName);
        entity.setName(deviceName);
        entity.setDescription(orEmpty(dto.getDescription()));
        entity.setDriver(driver);
        entity.setModel(defaultInt(dto.getModel(), 0));
        entity.setDeviceIdString(deviceIdString);
        entity.setScanRateMs(defaultInt(dto.getScanRateMs(), 1000));
        entity.setConnectionTimeoutSeconds(defaultInt(dto.getConnectionTimeoutSeconds(), 3));
        entity.setRequestTimeoutMilliseconds(defaultInt(dto.getRequestTimeoutMilliseconds(), 1000));
        entity.setRetryAttempts(defaultInt(dto.getRetryAttempts(), 3));
        entity.setKepwareProjectId(mqttSync.projectIdOrNull(kepwareResponse));
        entity.setSyncStatus("SYNCED");
        return entity;
    }

    private SignalMasterEntity toNewSignal(
            String channelName,
            String deviceName,
            String tagName,
            AssetDTO.TagDTO tag) {

        SignalMasterEntity signal = new SignalMasterEntity();
        signal.setSignalName(tagName);
        signal.setTagPath(tagPath(channelName, deviceName, tagName));
        signal.setEnabled(true);
        signal.setSyncStatus("SYNCED");
        applyTagWithCreateDefaults(signal, tag);
        return signal;
    }

    private void applyTagWithCreateDefaults(SignalMasterEntity signal, AssetDTO.TagDTO tag) {
        signal.setDescription(orEmpty(tag.getDescription()));
        signal.setTagAddress(tag.getAddress() != null ? tag.getAddress().trim() : null);
        int dataType = defaultInt(tag.getDataType(), -1);
        signal.setKepwareDataType(dataType);
        signal.setDataType(String.valueOf(dataType));
        signal.setReadWriteAccess(defaultInt(tag.getReadWriteAccess(), 0));
        signal.setScanRateMilliseconds(defaultInt(tag.getScanRateMilliseconds(), 1000));
        signal.setSyncError(null);
    }

    private void applyNonNullTagFields(SignalMasterEntity signal, AssetDTO.TagDTO tag) {
        if (tag.getDescription() != null) {
            signal.setDescription(tag.getDescription());
        }
        if (tag.getAddress() != null) {
            signal.setTagAddress(tag.getAddress().trim());
        }
        if (tag.getDataType() != null) {
            signal.setKepwareDataType(tag.getDataType());
            signal.setDataType(String.valueOf(tag.getDataType()));
        }
        if (tag.getReadWriteAccess() != null) {
            signal.setReadWriteAccess(tag.getReadWriteAccess());
        }
        if (tag.getScanRateMilliseconds() != null) {
            signal.setScanRateMilliseconds(tag.getScanRateMilliseconds());
        }
    }

    private String resolveDeviceIdString(AssetDTO dto) {
        String optional = resolveOptionalDeviceIdString(dto);
        return optional != null ? optional : "<127.0.0.1>.1";
    }

    private String resolveOptionalDeviceIdString(AssetDTO dto) {
        if (hasText(dto.getDeviceIdString())) {
            return dto.getDeviceIdString().trim();
        }
        if (hasText(dto.getIpAddress())) {
            return "<" + dto.getIpAddress().trim() + ">.1";
        }
        return null;
    }

    private String channelPath(String channelName) {
        return CHANNELS_PATH + "/" + mqttSync.encode(channelName);
    }

    private String deviceCollectionPath(String channelName) {
        return channelPath(channelName) + "/devices";
    }

    private String devicePath(String channelName, String deviceName) {
        return deviceCollectionPath(channelName) + "/" + mqttSync.encode(deviceName);
    }

    private String deviceTagsPath(String channelName, String deviceName) {
        return devicePath(channelName, deviceName) + "/tags";
    }

    private String tagPathUrl(String channelName, String deviceName, String tagName) {
        return deviceTagsPath(channelName, deviceName) + "/" + mqttSync.encode(tagName);
    }

    private String tagPath(String channelName, String deviceName, String tagName) {
        return channelName + "." + deviceName + "." + tagName;
    }

    private String json(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value);
        }
    }

    private static int defaultInt(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private DeviceResponse toResponse(DeviceEntity entity) {
        String safeSeries = hasText(entity.getSeriesNumber())
                ? mqttSync.sanitizeIdentifier(entity.getSeriesNumber())
                : null;
        String mqttClient = safeSeries != null ? mqttSync.mqttClientName(safeSeries) : null;
        List<String> tagPaths = entity.getSignals().stream()
                .filter(SignalMasterEntity::isEnabled)
                .map(SignalMasterEntity::getTagPath)
                .toList();
        List<String> groupNames = entity.getId() != null
                ? signalGroupRepository.findByDeviceIdOrderByGroupNameAsc(entity.getId()).stream()
                        .map(SignalGroupEntity::getGroupName)
                        .toList()
                : List.of();

        return new DeviceResponse(
                entity.getId(),
                entity.getSeriesNumber(),
                entity.getChannelName(),
                entity.getName(),
                entity.getDescription(),
                entity.getDriver(),
                entity.getModel(),
                entity.getDeviceIdString(),
                entity.getScanRateMs(),
                entity.getConnectionTimeoutSeconds(),
                entity.getRequestTimeoutMilliseconds(),
                entity.getRetryAttempts(),
                mqttClient,
                tagPaths,
                groupNames,
                entity.getKepwareProjectId(),
                entity.getSyncStatus(),
                entity.getSyncError(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private record ResolvedTag(String name, AssetDTO.TagDTO tag) {
    }

    private record ResolvedUpdateTag(String lookupName, String newName, AssetDTO.TagDTO tag) {
    }
}
