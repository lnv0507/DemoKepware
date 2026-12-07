package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.dto.AssetDTO;
import com.udc.demo.dto.SignalGroupDTO;
import com.udc.demo.dto.SignalGroupResponse;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalGroupEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.repository.DeviceRepository;
import com.udc.demo.repository.SignalGroupRepository;
import com.udc.demo.repository.SignalMasterRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * Unified Signal Group service ("create 1, update all"): manages Kepware
 * {@code tag_groups}, PostgreSQL {@code signal_group_master}/{@code signal_master},
 * and Kepware IoT Gateway MQTT items together by machine {@code seriesNumber}.
 */
@Service
@RequiredArgsConstructor
public class SignalGroupService {

    private static final Logger log = LoggerFactory.getLogger(SignalGroupService.class);
    private static final String CHANNELS_PATH = "/config/v1/project/channels";

    private final KepwareConfigClient kepware;
    private final ObjectMapper objectMapper;
    private final DeviceRepository deviceRepository;
    private final SignalGroupRepository signalGroupRepository;
    private final SignalMasterRepository signalMasterRepository;
    private final KepwareMqttSyncHelper mqttSync;

    @Transactional
    public SignalGroupResponse createGroup(String seriesNumber, SignalGroupDTO dto) {
        DeviceEntity device = findDeviceBySeriesNumber(seriesNumber);
        return createGroupForDevice(device, dto);
    }

    @Transactional
    public SignalGroupResponse createGroupForDevice(DeviceEntity device, SignalGroupDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        String safeSeries = mqttSync.sanitizeIdentifier(device.getSeriesNumber().trim());
        String channelName = device.getChannelName();
        String deviceName = device.getName();

        String groupName = hasText(dto.getGroupName())
                ? dto.getGroupName().trim()
                : generateGroupName(device, safeSeries);

        if (signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), groupName)) {
            throw new IllegalArgumentException(
                    "Signal group already exists: " + groupName + " on device " + device.getSeriesNumber());
        }

        List<ResolvedTag> resolvedSignals = resolveCreateSignals(dto.getSignals(), safeSeries, groupName);
        String mqttClient = mqttSync.mqttClientName(safeSeries);

        boolean createdGroupInKepware = false;
        boolean createdMqttInKepware = false;
        List<String> createdTagUrls = new ArrayList<>();
        List<String> createdIotServerTags = new ArrayList<>();

        try {
            String kepwareGroupUrl = tagGroupPath(channelName, deviceName, groupName);
            if (!mqttSync.exists(kepwareGroupUrl)) {
                Map<String, Object> groupBody = new LinkedHashMap<>();
                groupBody.put("common.ALLTYPES_NAME", groupName);
                groupBody.put("common.ALLTYPES_DESCRIPTION", orEmpty(dto.getDescription()));
                kepware.post(tagGroupsCollectionPath(channelName, deviceName), json(groupBody));
                createdGroupInKepware = true;
            }

            SignalGroupEntity group = new SignalGroupEntity();
            group.setDevice(device);
            group.setGroupName(groupName);
            group.setDescription(orEmpty(dto.getDescription()));
            group = signalGroupRepository.save(group);

            List<SignalMasterEntity> savedSignals = new ArrayList<>(resolvedSignals.size());
            String tagsCollectionUrl = groupTagsCollectionPath(channelName, deviceName, groupName);
            for (ResolvedTag item : resolvedSignals) {
                kepware.post(tagsCollectionUrl, json(tagCreateBody(item.name(), item.tag())));
                createdTagUrls.add(groupTagPath(channelName, deviceName, groupName, item.name()));

                String fullTagPath = serverTagPath(channelName, deviceName, groupName, item.name());
                SignalMasterEntity signal = signalMasterRepository.findByTagPath(fullTagPath)
                        .orElseGet(SignalMasterEntity::new);
                signal.setDevice(device);
                signal.setSignalGroup(group);
                signal.setSignalName(item.name());
                signal.setTagPath(fullTagPath);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");
                applyTagWithCreateDefaults(signal, item.tag());
                savedSignals.add(signalMasterRepository.save(signal));
            }

            createdMqttInKepware = mqttSync.ensureMqttClient(mqttClient, safeSeries, dto.getMqtt());

            for (ResolvedTag item : resolvedSignals) {
                String serverTag = serverTagPath(channelName, deviceName, groupName, item.name());
                mqttSync.upsertIotItem(mqttClient, safeSeries, serverTag, groupName + "_" + item.name());
                createdIotServerTags.add(serverTag);
            }

            return toResponse(device, group, savedSignals);
        } catch (RuntimeException ex) {
            log.error("Signal group creation failed for seriesNumber={}, groupName={}, rolling back Kepware",
                    device.getSeriesNumber(), groupName, ex);
            for (String serverTag : createdIotServerTags) {
                try {
                    mqttSync.deleteIotItemByServerTag(mqttClient, serverTag);
                } catch (RuntimeException rollbackEx) {
                    log.warn("Rollback could not delete MQTT item for {}: {}", serverTag, rollbackEx.getMessage());
                }
            }
            if (createdMqttInKepware) {
                mqttSync.quietDelete(mqttSync.mqttClientPath(mqttClient));
            }
            if (createdGroupInKepware) {
                mqttSync.quietDelete(tagGroupPath(channelName, deviceName, groupName));
            } else {
                for (String tagUrl : createdTagUrls) {
                    mqttSync.quietDelete(tagUrl);
                }
            }
            throw ex;
        }
    }

    @Transactional
    public SignalGroupResponse updateGroup(String seriesNumber, String pathGroupName, SignalGroupDTO dto) {
        DeviceEntity device = findDeviceBySeriesNumber(seriesNumber);
        return updateGroupForDevice(device, pathGroupName, dto);
    }

    @Transactional
    public SignalGroupResponse updateGroupForDevice(
            DeviceEntity device,
            String pathGroupName,
            SignalGroupDTO dto) {

        if (dto == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        String lookupGroupName = hasText(pathGroupName)
                ? pathGroupName.trim()
                : (hasText(dto.getOldGroupName())
                        ? dto.getOldGroupName().trim()
                        : (hasText(dto.getGroupName()) ? dto.getGroupName().trim() : null));

        if (!hasText(lookupGroupName)) {
            throw new IllegalArgumentException("groupName is required");
        }

        String targetGroupName = hasText(dto.getGroupName()) ? dto.getGroupName().trim() : lookupGroupName;
        boolean isGroupRename = !lookupGroupName.equals(targetGroupName);

        SignalGroupEntity group = signalGroupRepository
                .findByDeviceIdAndGroupName(device.getId(), lookupGroupName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Signal group not found: " + lookupGroupName + " on device " + device.getSeriesNumber()));

        if (isGroupRename && signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), targetGroupName)) {
            throw new IllegalArgumentException("Target signal group already exists: " + targetGroupName);
        }

        String safeSeries = mqttSync.sanitizeIdentifier(device.getSeriesNumber().trim());
        String channelName = device.getChannelName();
        String deviceName = device.getName();
        String mqttClient = mqttSync.mqttClientName(safeSeries);

        syncKepwareGroup(channelName, deviceName, lookupGroupName, targetGroupName, isGroupRename, dto);

        group.setGroupName(targetGroupName);
        if (dto.getDescription() != null) {
            group.setDescription(dto.getDescription());
        }
        group = signalGroupRepository.save(group);

        if (isGroupRename) {
            List<SignalMasterEntity> groupSignals = signalMasterRepository.findBySignalGroupId(group.getId());
            for (SignalMasterEntity signal : groupSignals) {
                String oldServerTag = signal.getTagPath();
                String newServerTag = serverTagPath(channelName, deviceName, targetGroupName, signal.getSignalName());
                signal.setTagPath(newServerTag);
                signalMasterRepository.save(signal);

                if (signal.isEnabled()) {
                    mqttSync.deleteIotItemByServerTag(mqttClient, oldServerTag);
                    mqttSync.upsertIotItem(
                            mqttClient,
                            safeSeries,
                            newServerTag,
                            targetGroupName + "_" + signal.getSignalName());
                }
            }
        }

        if (!mqttSync.exists(mqttSync.mqttClientPath(mqttClient))) {
            mqttSync.ensureMqttClient(mqttClient, safeSeries, dto.getMqtt());
        } else if (dto.getMqtt() != null) {
            mqttSync.updateMqttClient(mqttClient, dto.getMqtt());
        }

        if (dto.getRemoveSignals() != null) {
            for (String rawName : dto.getRemoveSignals()) {
                if (!hasText(rawName)) {
                    continue;
                }
                removeSignalFromGroup(device, group, safeSeries, channelName, deviceName, targetGroupName,
                        mqttClient, rawName.trim());
            }
        }

        if (dto.getSignals() != null && !dto.getSignals().isEmpty()) {
            List<ResolvedUpdateTag> updates = resolveUpdateSignals(dto.getSignals());
            for (ResolvedUpdateTag item : updates) {
                upsertSignalInGroup(device, group, safeSeries, channelName, deviceName, targetGroupName,
                        mqttClient, item);
            }
        }

        return toResponse(device, group, signalMasterRepository.findBySignalGroupId(group.getId()));
    }

    @Transactional(readOnly = true)
    public List<SignalGroupResponse> listGroups(String seriesNumber) {
        DeviceEntity device = findDeviceBySeriesNumber(seriesNumber);
        return signalGroupRepository.findByDeviceIdOrderByGroupNameAsc(device.getId())
                .stream()
                .map(group -> toResponse(device, group, signalMasterRepository.findBySignalGroupId(group.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SignalGroupResponse getGroup(String seriesNumber, String groupName) {
        DeviceEntity device = findDeviceBySeriesNumber(seriesNumber);
        if (!hasText(groupName)) {
            throw new IllegalArgumentException("groupName is required");
        }
        SignalGroupEntity group = signalGroupRepository
                .findByDeviceIdAndGroupName(device.getId(), groupName.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Signal group not found: " + groupName.trim() + " on device " + device.getSeriesNumber()));
        return toResponse(device, group, signalMasterRepository.findBySignalGroupId(group.getId()));
    }

    @Transactional
    public void deleteGroup(String seriesNumber, String groupName) {
        DeviceEntity device = findDeviceBySeriesNumber(seriesNumber);
        deleteGroupForDevice(device, groupName);
    }

    @Transactional
    public void deleteGroupForDevice(DeviceEntity device, String groupName) {
        if (!hasText(groupName)) {
            throw new IllegalArgumentException("groupName is required");
        }
        String trimmedGroup = groupName.trim();
        SignalGroupEntity group = signalGroupRepository
                .findByDeviceIdAndGroupName(device.getId(), trimmedGroup)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Signal group not found: " + trimmedGroup + " on device " + device.getSeriesNumber()));

        String safeSeries = mqttSync.sanitizeIdentifier(device.getSeriesNumber().trim());
        String mqttClient = mqttSync.mqttClientName(safeSeries);

        List<SignalMasterEntity> groupSignals = signalMasterRepository.findBySignalGroupId(group.getId());
        for (SignalMasterEntity signal : groupSignals) {
            mqttSync.deleteIotItemByServerTag(mqttClient, signal.getTagPath());
            signal.setSignalGroup(null);
            signal.setEnabled(false);
            signal.setSyncStatus("DELETED");
            signal.setSyncError(null);
        }
        if (!groupSignals.isEmpty()) {
            signalMasterRepository.saveAll(groupSignals);
        }

        String kepwareGroupUrl = tagGroupPath(device.getChannelName(), device.getName(), trimmedGroup);
        if (mqttSync.exists(kepwareGroupUrl)) {
            kepware.delete(kepwareGroupUrl);
        }

        signalGroupRepository.delete(group);
    }

    // --------------------------------------------------------- internal sync

    private void syncKepwareGroup(
            String channelName,
            String deviceName,
            String lookupGroupName,
            String targetGroupName,
            boolean isGroupRename,
            SignalGroupDTO dto) {

        String lookupUrl = tagGroupPath(channelName, deviceName, lookupGroupName);
        if (mqttSync.exists(lookupUrl)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("PROJECT_ID", mqttSync.projectId(kepware.get(lookupUrl)));
            if (isGroupRename) {
                body.put("common.ALLTYPES_NAME", targetGroupName);
            }
            if (dto.getDescription() != null) {
                body.put("common.ALLTYPES_DESCRIPTION", dto.getDescription());
            }
            if (body.size() > 1) {
                kepware.put(lookupUrl, json(body));
            }
        } else {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("common.ALLTYPES_NAME", targetGroupName);
            body.put("common.ALLTYPES_DESCRIPTION", orEmpty(dto.getDescription()));
            kepware.post(tagGroupsCollectionPath(channelName, deviceName), json(body));
        }
    }

    private void removeSignalFromGroup(
            DeviceEntity device,
            SignalGroupEntity group,
            String safeSeries,
            String channelName,
            String deviceName,
            String groupName,
            String mqttClient,
            String tagName) {

        String kepwareTagUrl = groupTagPath(channelName, deviceName, groupName, tagName);
        if (mqttSync.exists(kepwareTagUrl)) {
            kepware.delete(kepwareTagUrl);
        }

        String fullTagPath = serverTagPath(channelName, deviceName, groupName, tagName);
        mqttSync.deleteIotItemByServerTag(mqttClient, fullTagPath);

        signalMasterRepository.findByTagPath(fullTagPath).ifPresent(signal -> {
            signal.setEnabled(false);
            signal.setSyncStatus("DELETED");
            signal.setSyncError(null);
            signalMasterRepository.save(signal);
        });
    }

    private void upsertSignalInGroup(
            DeviceEntity device,
            SignalGroupEntity group,
            String safeSeries,
            String channelName,
            String deviceName,
            String groupName,
            String mqttClient,
            ResolvedUpdateTag resolved) {

        String lookupName = resolved.lookupName();
        String newName = resolved.newName();
        AssetDTO.TagDTO tag = resolved.tag();

        String lookupServerTag = serverTagPath(channelName, deviceName, groupName, lookupName);
        String newServerTag = serverTagPath(channelName, deviceName, groupName, newName);
        boolean isRename = !lookupName.equals(newName);

        SignalMasterEntity signal = signalMasterRepository.findByTagPath(lookupServerTag).orElse(null);

        if (isRename) {
            SignalMasterEntity conflicting = signalMasterRepository.findByTagPath(newServerTag).orElse(null);
            if (conflicting != null) {
                if (conflicting.isEnabled()) {
                    throw new IllegalArgumentException("Target signal name already exists in group: " + newName);
                }
                signalMasterRepository.delete(conflicting);
            }
        }

        String lookupKepwareUrl = groupTagPath(channelName, deviceName, groupName, lookupName);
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
                signal = new SignalMasterEntity();
                signal.setDevice(device);
                signal.setSignalGroup(group);
                signal.setSignalName(newName);
                signal.setTagPath(newServerTag);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");
                applyTagWithCreateDefaults(signal, tag);
            } else {
                signal.setDevice(device);
                signal.setSignalGroup(group);
                signal.setSignalName(newName);
                signal.setTagPath(newServerTag);
                signal.setEnabled(true);
                signal.setSyncStatus("SYNCED");
                signal.setSyncError(null);
                applyNonNullTagFields(signal, tag);
            }
        } else {
            if (!hasText(tag.getAddress())) {
                throw new IllegalArgumentException("Tag address is required for new signal: " + newName);
            }
            kepware.post(groupTagsCollectionPath(channelName, deviceName, groupName),
                    json(tagCreateBody(newName, tag)));

            if (signal == null) {
                signal = new SignalMasterEntity();
            }
            signal.setDevice(device);
            signal.setSignalGroup(group);
            signal.setSignalName(newName);
            signal.setTagPath(newServerTag);
            signal.setEnabled(true);
            signal.setSyncStatus("SYNCED");
            signal.setSyncError(null);
            applyTagWithCreateDefaults(signal, tag);
        }

        signalMasterRepository.save(signal);

        if (isRename) {
            mqttSync.deleteIotItemByServerTag(mqttClient, lookupServerTag);
        }

        mqttSync.upsertIotItem(mqttClient, safeSeries, newServerTag, groupName + "_" + newName);
    }

    // --------------------------------------------------------------- helpers

    private DeviceEntity findDeviceBySeriesNumber(String seriesNumber) {
        if (!hasText(seriesNumber)) {
            throw new IllegalArgumentException("seriesNumber is required");
        }
        return deviceRepository.findBySeriesNumber(seriesNumber.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Asset not found with seriesNumber: " + seriesNumber.trim()));
    }

    private String generateGroupName(DeviceEntity device, String safeSeries) {
        for (int i = 0; i < 20; i++) {
            int suffix = ThreadLocalRandom.current().nextInt(1000, 10_000);
            String candidate = "GRP_" + safeSeries + "_" + suffix;
            if (!signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), candidate)
                    && !mqttSync.exists(tagGroupPath(device.getChannelName(), device.getName(), candidate))) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique signal group name for series: " + safeSeries);
    }

    private List<ResolvedTag> resolveCreateSignals(
            List<AssetDTO.TagDTO> signals,
            String safeSeries,
            String groupName) {

        if (signals == null || signals.isEmpty()) {
            return List.of();
        }
        List<ResolvedTag> resolved = new ArrayList<>(signals.size());
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < signals.size(); i++) {
            AssetDTO.TagDTO tag = signals.get(i);
            if (!hasText(tag.getAddress())) {
                throw new IllegalArgumentException("Signal address is required at index " + i);
            }
            String name = hasText(tag.getName())
                    ? tag.getName().trim()
                    : "TAG_" + safeSeries + "_" + groupName + "_" + (i + 1);
            if (!seen.add(name)) {
                throw new IllegalArgumentException("Duplicate signal name in group: " + name);
            }
            resolved.add(new ResolvedTag(name, tag));
        }
        return resolved;
    }

    private List<ResolvedUpdateTag> resolveUpdateSignals(List<AssetDTO.TagDTO> signals) {
        List<ResolvedUpdateTag> resolved = new ArrayList<>(signals.size());
        Set<String> seenNewNames = new HashSet<>();
        for (AssetDTO.TagDTO tag : signals) {
            if (!hasText(tag.getName()) && !hasText(tag.getOldName())) {
                throw new IllegalArgumentException("Signal name or oldName is required on update");
            }
            String lookupName = hasText(tag.getOldName()) ? tag.getOldName().trim() : tag.getName().trim();
            String newName = hasText(tag.getName()) ? tag.getName().trim() : lookupName;
            if (!seenNewNames.add(newName)) {
                throw new IllegalArgumentException("Duplicate target signal name in group: " + newName);
            }
            resolved.add(new ResolvedUpdateTag(lookupName, newName, tag));
        }
        return resolved;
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

    private String tagGroupsCollectionPath(String channelName, String deviceName) {
        return CHANNELS_PATH + "/" + mqttSync.encode(channelName)
                + "/devices/" + mqttSync.encode(deviceName)
                + "/tag_groups";
    }

    private String tagGroupPath(String channelName, String deviceName, String groupName) {
        return tagGroupsCollectionPath(channelName, deviceName) + "/" + mqttSync.encode(groupName);
    }

    private String groupTagsCollectionPath(String channelName, String deviceName, String groupName) {
        return tagGroupPath(channelName, deviceName, groupName) + "/tags";
    }

    private String groupTagPath(String channelName, String deviceName, String groupName, String tagName) {
        return groupTagsCollectionPath(channelName, deviceName, groupName) + "/" + mqttSync.encode(tagName);
    }

    private String serverTagPath(String channelName, String deviceName, String groupName, String tagName) {
        return channelName + "." + deviceName + "." + groupName + "." + tagName;
    }

    private SignalGroupResponse toResponse(
            DeviceEntity device,
            SignalGroupEntity group,
            List<SignalMasterEntity> signals) {

        String safeSeries = mqttSync.sanitizeIdentifier(device.getSeriesNumber().trim());
        List<SignalGroupResponse.SignalItem> items = signals.stream()
                .filter(SignalMasterEntity::isEnabled)
                .map(s -> new SignalGroupResponse.SignalItem(
                        s.getId(),
                        s.getSignalName(),
                        s.getTagPath(),
                        s.getTagAddress(),
                        s.getKepwareDataType(),
                        s.getReadWriteAccess(),
                        s.getScanRateMilliseconds(),
                        s.getDescription(),
                        s.isEnabled()))
                .toList();

        return new SignalGroupResponse(
                group.getId(),
                device.getSeriesNumber(),
                device.getChannelName(),
                device.getName(),
                group.getGroupName(),
                group.getDescription(),
                mqttSync.mqttClientName(safeSeries),
                items,
                group.getCreatedAt(),
                group.getUpdatedAt());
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

    private record ResolvedTag(String name, AssetDTO.TagDTO tag) {
    }

    private record ResolvedUpdateTag(String lookupName, String newName, AssetDTO.TagDTO tag) {
    }
}
