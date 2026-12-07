package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.config.MqttProperties;
import com.udc.demo.dto.AssetDTO;
import com.udc.demo.dto.SignalGroupDTO;
import com.udc.demo.dto.SignalGroupResponse;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalGroupEntity;
import com.udc.demo.entity.SignalMasterEntity;
import com.udc.demo.exception.KepwareApiException;
import com.udc.demo.repository.DeviceRepository;
import com.udc.demo.repository.SignalGroupRepository;
import com.udc.demo.repository.SignalMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignalGroupServiceTest {

    @Mock
    private KepwareConfigClient kepware;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private SignalGroupRepository signalGroupRepository;

    @Mock
    private SignalMasterRepository signalMasterRepository;

    private ObjectMapper objectMapper;
    private KepwareMqttSyncHelper mqttSync;
    private SignalGroupService signalGroupService;

    private DeviceEntity device;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        MqttProperties mqttProperties = new MqttProperties(
                "tcp://localhost:1883",
                "spring-kepware-subscriber",
                "lamlam",
                null,
                "iotgateway/#",
                1,
                30000L);
        mqttSync = new KepwareMqttSyncHelper(kepware, objectMapper, mqttProperties);
        signalGroupService = new SignalGroupService(
                kepware,
                objectMapper,
                deviceRepository,
                signalGroupRepository,
                signalMasterRepository,
                mqttSync);

        device = new DeviceEntity();
        device.setId(UUID.randomUUID());
        device.setSeriesNumber("SN-2026-001");
        device.setChannelName("CH_SN_2026_001_1234");
        device.setName("DEV_SN_2026_001");
    }

    private KepwareApiException notFound(String path) {
        return new KepwareApiException(
                HttpStatus.NOT_FOUND,
                HttpMethod.GET,
                URI.create("https://127.0.0.1:57512" + path),
                "Not found",
                "");
    }

    @Test
    void createGroup_createsKepwareGroupTagsDbEntitiesAndMqttItems() {
        SignalGroupDTO dto = new SignalGroupDTO();
        dto.setGroupName("Motor");
        dto.setDescription("Motor telemetry");

        AssetDTO.TagDTO speed = new AssetDTO.TagDTO();
        speed.setName("Speed");
        speed.setAddress("400001");
        speed.setDataType(8);

        AssetDTO.TagDTO unnamed = new AssetDTO.TagDTO();
        unnamed.setAddress("400002");

        dto.setSignals(List.of(speed, unnamed));

        when(deviceRepository.findBySeriesNumber("SN-2026-001")).thenReturn(Optional.of(device));
        when(signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), "Motor")).thenReturn(false);
        doAnswer(inv -> {
            throw notFound(inv.getArgument(0));
        }).when(kepware).get(anyString());
        doReturn(Map.of("PROJECT_ID", 99))
                .when(kepware).get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001");
        doReturn(List.of())
                .when(kepware).get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items");
        when(signalGroupRepository.save(any(SignalGroupEntity.class))).thenAnswer(inv -> {
            SignalGroupEntity g = inv.getArgument(0);
            g.setId(UUID.randomUUID());
            return g;
        });
        when(signalMasterRepository.findByTagPath(anyString())).thenReturn(Optional.empty());
        when(signalMasterRepository.save(any(SignalMasterEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        SignalGroupResponse response = signalGroupService.createGroup("SN-2026-001", dto);

        assertEquals("Motor", response.groupName());
        assertEquals("MQTT_SN_2026_001", response.mqttClientName());
        assertEquals(2, response.signals().size());
        assertEquals("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed", response.signals().get(0).tagPath());
        assertEquals("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.TAG_SN_2026_001_Motor_2",
                response.signals().get(1).tagPath());

        verify(kepware).post(
                eq("/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"Motor\"")));
        verify(kepware).post(
                eq("/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor/tags"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"Speed\"")));
        verify(kepware).post(
                eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"),
                argThat(json -> json.contains(
                        "\"iot_gateway.IOT_ITEM_SERVER_TAG\":\"CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed\"")));
    }

    @Test
    void createGroup_rollsBackKepwareGroupAndMqttItemsOnFailure() {
        SignalGroupDTO dto = new SignalGroupDTO();
        dto.setGroupName("Motor");

        AssetDTO.TagDTO speed = new AssetDTO.TagDTO();
        speed.setName("Speed");
        speed.setAddress("400001");
        dto.setSignals(List.of(speed));

        when(deviceRepository.findBySeriesNumber("SN-2026-001")).thenReturn(Optional.of(device));
        when(signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), "Motor")).thenReturn(false);
        doAnswer(inv -> {
            throw notFound(inv.getArgument(0));
        }).when(kepware).get(anyString());
        doReturn(Map.of("PROJECT_ID", 99))
                .when(kepware).get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001");
        doReturn(List.of())
                .when(kepware).get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items");
        when(signalGroupRepository.save(any(SignalGroupEntity.class))).thenAnswer(inv -> {
            SignalGroupEntity g = inv.getArgument(0);
            g.setId(UUID.randomUUID());
            return g;
        });
        when(signalMasterRepository.findByTagPath(anyString())).thenReturn(Optional.empty());
        when(signalMasterRepository.save(any(SignalMasterEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        doReturn(Map.of("PROJECT_ID", 10)).when(kepware).post(anyString(), anyString());
        doThrow(new RuntimeException("MQTT item failed"))
                .when(kepware).post(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"),
                        anyString());

        assertThrows(RuntimeException.class, () -> signalGroupService.createGroup("SN-2026-001", dto));

        verify(kepware).delete(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor");
    }

    @Test
    void updateGroup_renamesGroupEditsRenamesAddsRemovesSignalsAndSyncsMqtt() {
        UUID groupId = UUID.randomUUID();
        SignalGroupEntity group = new SignalGroupEntity();
        group.setId(groupId);
        group.setDevice(device);
        group.setGroupName("Motor");
        group.setDescription("Old desc");

        SignalMasterEntity sigSpeed = new SignalMasterEntity();
        sigSpeed.setSignalName("Speed");
        sigSpeed.setTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed");
        sigSpeed.setTagAddress("400001");
        sigSpeed.setKepwareDataType(8);
        sigSpeed.setEnabled(true);
        sigSpeed.setSignalGroup(group);

        SignalMasterEntity sigOld = new SignalMasterEntity();
        sigOld.setSignalName("OldSig");
        sigOld.setTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.OldSig");
        sigOld.setTagAddress("400002");
        sigOld.setEnabled(true);
        sigOld.setSignalGroup(group);

        SignalMasterEntity sigDrop = new SignalMasterEntity();
        sigDrop.setSignalName("DropSig");
        sigDrop.setTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.DropSig");
        sigDrop.setTagAddress("400003");
        sigDrop.setEnabled(true);
        sigDrop.setSignalGroup(group);

        when(deviceRepository.findBySeriesNumber("SN-2026-001")).thenReturn(Optional.of(device));
        when(signalGroupRepository.findByDeviceIdAndGroupName(device.getId(), "Motor"))
                .thenReturn(Optional.of(group));
        when(signalGroupRepository.existsByDeviceIdAndGroupName(device.getId(), "MainMotor")).thenReturn(false);
        when(signalGroupRepository.save(any(SignalGroupEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(signalMasterRepository.findBySignalGroupId(groupId))
                .thenReturn(List.of(sigSpeed, sigOld, sigDrop));
        when(signalMasterRepository.save(any(SignalMasterEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        when(kepware.get("/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor"))
                .thenReturn(Map.of("PROJECT_ID", 10));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001"))
                .thenReturn(Map.of("PROJECT_ID", 20));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"))
                .thenReturn(List.of(
                        Map.of(
                                "PROJECT_ID", 301,
                                "common.ALLTYPES_NAME", "ITEM_SPEED_OLD",
                                "iot_gateway.IOT_ITEM_SERVER_TAG",
                                "CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed"),
                        Map.of(
                                "PROJECT_ID", 302,
                                "common.ALLTYPES_NAME", "ITEM_SPEED_NEW",
                                "iot_gateway.IOT_ITEM_SERVER_TAG",
                                "CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.Speed"),
                        Map.of(
                                "PROJECT_ID", 303,
                                "common.ALLTYPES_NAME", "ITEM_OLDSIG",
                                "iot_gateway.IOT_ITEM_SERVER_TAG",
                                "CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.OldSig"),
                        Map.of(
                                "PROJECT_ID", 304,
                                "common.ALLTYPES_NAME", "ITEM_DROPSIG",
                                "iot_gateway.IOT_ITEM_SERVER_TAG",
                                "CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.DropSig")));

        when(kepware.get(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/MainMotor/tags/DropSig"))
                .thenReturn(Map.of("PROJECT_ID", 401));
        when(kepware.get(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/MainMotor/tags/Speed"))
                .thenReturn(Map.of("PROJECT_ID", 402));
        when(kepware.get(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/MainMotor/tags/OldSig"))
                .thenReturn(Map.of("PROJECT_ID", 403));
        when(kepware.get(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/MainMotor/tags/AddedSig"))
                .thenThrow(notFound("/tags/AddedSig"));

        when(signalMasterRepository.findByTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.DropSig"))
                .thenReturn(Optional.of(sigDrop));
        when(signalMasterRepository.findByTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.Speed"))
                .thenReturn(Optional.of(sigSpeed));
        when(signalMasterRepository.findByTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.OldSig"))
                .thenReturn(Optional.of(sigOld));
        when(signalMasterRepository.findByTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.RenamedSig"))
                .thenReturn(Optional.empty());
        when(signalMasterRepository.findByTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.AddedSig"))
                .thenReturn(Optional.empty());

        SignalGroupDTO update = new SignalGroupDTO();
        update.setGroupName("MainMotor");
        update.setDescription("Main motor group");

        AssetDTO.MqttDTO mqtt = new AssetDTO.MqttDTO();
        mqtt.setPublishType(0);
        mqtt.setRateMs(1000L);
        update.setMqtt(mqtt);

        update.setRemoveSignals(List.of("DropSig"));

        AssetDTO.TagDTO editSpeed = new AssetDTO.TagDTO();
        editSpeed.setName("Speed");
        editSpeed.setAddress("400010");

        AssetDTO.TagDTO renameOld = new AssetDTO.TagDTO();
        renameOld.setOldName("OldSig");
        renameOld.setName("RenamedSig");

        AssetDTO.TagDTO addSig = new AssetDTO.TagDTO();
        addSig.setName("AddedSig");
        addSig.setAddress("400020");

        update.setSignals(List.of(editSpeed, renameOld, addSig));

        SignalGroupResponse response = signalGroupService.updateGroup("SN-2026-001", "Motor", update);

        assertEquals("MainMotor", response.groupName());
        assertEquals("Main motor group", response.description());
        assertFalse(sigDrop.isEnabled());
        assertEquals("400010", sigSpeed.getTagAddress());
        assertEquals(8, sigSpeed.getKepwareDataType()); // preserved untouched field
        assertEquals("RenamedSig", sigOld.getSignalName());
        assertEquals("CH_SN_2026_001_1234.DEV_SN_2026_001.MainMotor.RenamedSig", sigOld.getTagPath());

        verify(kepware).put(
                eq("/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"MainMotor\"")));
        verify(kepware).put(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001"), anyString());
        verify(kepware).delete(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/MainMotor/tags/DropSig");
        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items/ITEM_DROPSIG");
        verify(kepware, times(2)).put(
                eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items/ITEM_SPEED_NEW"),
                anyString());
        verify(kepware, never()).post(
                eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"),
                argThat(json -> json.contains("MainMotor.Speed")));
        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items/ITEM_OLDSIG");
        verify(kepware).post(
                eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"),
                argThat(json -> json.contains("MainMotor.RenamedSig")));
        verify(kepware).post(
                eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"),
                argThat(json -> json.contains("MainMotor.AddedSig")));
    }

    @Test
    void deleteGroup_deletesMqttItemsKepwareGroupAndDbGroup() {
        UUID groupId = UUID.randomUUID();
        SignalGroupEntity group = new SignalGroupEntity();
        group.setId(groupId);
        group.setDevice(device);
        group.setGroupName("Motor");

        SignalMasterEntity sig = new SignalMasterEntity();
        sig.setSignalName("Speed");
        sig.setTagPath("CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed");
        sig.setSignalGroup(group);
        sig.setEnabled(true);

        when(deviceRepository.findBySeriesNumber("SN-2026-001")).thenReturn(Optional.of(device));
        when(signalGroupRepository.findByDeviceIdAndGroupName(device.getId(), "Motor"))
                .thenReturn(Optional.of(group));
        when(signalMasterRepository.findBySignalGroupId(groupId)).thenReturn(List.of(sig));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items"))
                .thenReturn(List.of(Map.of(
                        "PROJECT_ID", 301,
                        "common.ALLTYPES_NAME", "ITEM_MOTOR_SPEED",
                        "iot_gateway.IOT_ITEM_SERVER_TAG",
                        "CH_SN_2026_001_1234.DEV_SN_2026_001.Motor.Speed")));
        when(kepware.get("/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor"))
                .thenReturn(Map.of("PROJECT_ID", 10));

        signalGroupService.deleteGroup("SN-2026-001", "Motor");

        assertNull(sig.getSignalGroup());
        assertFalse(sig.isEnabled());
        assertEquals("DELETED", sig.getSyncStatus());
        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items/ITEM_MOTOR_SPEED");
        verify(kepware).delete(
                "/config/v1/project/channels/CH_SN_2026_001_1234/devices/DEV_SN_2026_001/tag_groups/Motor");
        verify(signalGroupRepository).delete(group);
    }
}
