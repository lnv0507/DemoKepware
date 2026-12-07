package com.udc.demo.service;

import com.udc.demo.config.KepwareConfigClient;
import com.udc.demo.config.MqttProperties;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssetServiceTest {

    @Mock
    private KepwareConfigClient kepware;

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private SignalGroupRepository signalGroupRepository;

    @Mock
    private SignalGroupService signalGroupService;

    private ObjectMapper objectMapper;
    private MqttProperties mqttProperties;
    private KepwareMqttSyncHelper mqttSync;
    private AssetService assetService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mqttProperties = new MqttProperties(
                "tcp://localhost:1883",
                "spring-kepware-subscriber",
                "lamlam",
                null,
                "iotgateway/#",
                1,
                30000L);
        mqttSync = new KepwareMqttSyncHelper(kepware, objectMapper, mqttProperties);
        assetService = new AssetService(
                kepware,
                objectMapper,
                channelRepository,
                deviceRepository,
                signalGroupRepository,
                signalGroupService,
                mqttSync);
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
    void registerAsset_withSeriesNumberOnly_autoCreatesChannelDeviceTagsAndMqtt() {
        AssetDTO request = new AssetDTO();
        request.setSeriesNumber("SN-2026 001");
        request.setIpAddress("192.168.1.50");

        AssetDTO.TagDTO unnamedTag = new AssetDTO.TagDTO();
        unnamedTag.setAddress("400001");
        unnamedTag.setDataType(8);

        AssetDTO.TagDTO namedTag = new AssetDTO.TagDTO();
        namedTag.setName("Pressure");
        namedTag.setAddress("400002");

        request.setTags(List.of(unnamedTag, namedTag));

        when(deviceRepository.existsBySeriesNumber("SN-2026 001")).thenReturn(false);
        when(channelRepository.existsByName(anyString())).thenReturn(false);
        when(deviceRepository.existsByChannelNameAndName(anyString(), eq("DEV_SN_2026_001"))).thenReturn(false);
        when(channelRepository.findByName(anyString())).thenReturn(Optional.empty());
        when(kepware.get(anyString())).thenAnswer(inv -> {
            throw notFound(inv.getArgument(0));
        });
        when(kepware.post(anyString(), anyString())).thenReturn(Map.of("PROJECT_ID", 101));
        when(channelRepository.save(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(deviceRepository.save(any(DeviceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        DeviceResponse response = assetService.registerAsset(request);

        assertEquals("SN-2026 001", response.seriesNumber());
        assertTrue(response.channelName().matches("^CH_SN_2026_001_\\d{4}$"));
        assertEquals("DEV_SN_2026_001", response.name());
        assertEquals("<192.168.1.50>.1", response.deviceIdString());
        assertEquals("MQTT_SN_2026_001", response.mqttClientName());
        assertEquals(List.of(
                response.channelName() + ".DEV_SN_2026_001.TAG_SN_2026_001_1",
                response.channelName() + ".DEV_SN_2026_001.Pressure"),
                response.tagPaths());

        ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(kepware, times(7)).post(pathCaptor.capture(), bodyCaptor.capture());

        List<String> paths = pathCaptor.getAllValues();
        List<String> bodies = bodyCaptor.getAllValues();

        assertEquals("/config/v1/project/channels", paths.get(0));
        assertEquals("/config/v1/project/channels/" + response.channelName() + "/devices", paths.get(1));
        assertEquals("/config/v1/project/channels/" + response.channelName() + "/devices/DEV_SN_2026_001/tags",
                paths.get(2));
        assertTrue(bodies.get(2).contains("\"common.ALLTYPES_NAME\":\"TAG_SN_2026_001_1\""));
        assertTrue(bodies.get(3).contains("\"common.ALLTYPES_NAME\":\"Pressure\""));

        assertEquals("/config/v1/project/_iot_gateway/mqtt_clients", paths.get(4));
        assertTrue(bodies.get(4).contains("\"common.ALLTYPES_NAME\":\"MQTT_SN_2026_001\""));
        assertTrue(bodies.get(4).contains("\"iot_gateway.MQTT_CLIENT_TOPIC\":\"iotgateway/onchange/SN_2026_001\""));

        assertEquals("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN_2026_001/iot_items", paths.get(5));
        assertTrue(bodies.get(5).contains("\"common.ALLTYPES_NAME\":\"SN_2026_001_TAG_SN_2026_001_1\""));
        assertTrue(bodies.get(6).contains("\"common.ALLTYPES_NAME\":\"SN_2026_001_Pressure\""));
    }

    @Test
    void registerAsset_existingChannel_doesNotRecreateAndRollbackKeepsExistingChannel() {
        AssetDTO request = new AssetDTO();
        request.setSeriesNumber("SN100");
        request.setChannelName("ExistingCh");

        AssetDTO.TagDTO tag = new AssetDTO.TagDTO();
        tag.setName("Temp");
        tag.setAddress("400001");
        request.setTags(List.of(tag));

        ChannelEntity existingChannel = new ChannelEntity();
        existingChannel.setName("ExistingCh");

        when(deviceRepository.existsBySeriesNumber("SN100")).thenReturn(false);
        when(deviceRepository.existsByChannelNameAndName("ExistingCh", "DEV_SN100")).thenReturn(false);
        when(channelRepository.findByName("ExistingCh")).thenReturn(Optional.of(existingChannel));

        when(kepware.get("/config/v1/project/channels/ExistingCh")).thenReturn(Map.of("PROJECT_ID", 10));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN100"))
                .thenThrow(notFound("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN100"));

        when(kepware.post(eq("/config/v1/project/channels/ExistingCh/devices"), anyString()))
                .thenReturn(Map.of("PROJECT_ID", 20));
        when(kepware.post(eq("/config/v1/project/channels/ExistingCh/devices/DEV_SN100/tags"), anyString()))
                .thenReturn(Map.of("PROJECT_ID", 30));
        when(kepware.post(eq("/config/v1/project/_iot_gateway/mqtt_clients"), anyString()))
                .thenThrow(new RuntimeException("MQTT create failed"));

        assertThrows(RuntimeException.class, () -> assetService.registerAsset(request));

        verify(kepware, never()).post(eq("/config/v1/project/channels"), anyString());
        verify(kepware).delete("/config/v1/project/channels/ExistingCh/devices/DEV_SN100");
        verify(kepware, never()).delete("/config/v1/project/channels/ExistingCh");
    }

    @Test
    void registerAsset_newChannel_rollbackDeletesDeviceAndNewChannelOnMqttFailure() {
        AssetDTO request = new AssetDTO();
        request.setSeriesNumber("SN200");
        request.setChannelName("NewCh");

        AssetDTO.TagDTO tag = new AssetDTO.TagDTO();
        tag.setName("Temp");
        tag.setAddress("400001");
        request.setTags(List.of(tag));

        when(deviceRepository.existsBySeriesNumber("SN200")).thenReturn(false);
        when(deviceRepository.existsByChannelNameAndName("NewCh", "DEV_SN200")).thenReturn(false);
        when(channelRepository.findByName("NewCh")).thenReturn(Optional.empty());

        when(kepware.get("/config/v1/project/channels/NewCh"))
                .thenThrow(notFound("/config/v1/project/channels/NewCh"));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN200"))
                .thenThrow(notFound("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN200"));

        when(kepware.post(eq("/config/v1/project/channels"), anyString())).thenReturn(Map.of("PROJECT_ID", 11));
        when(kepware.post(eq("/config/v1/project/channels/NewCh/devices"), anyString())).thenReturn(Map.of("PROJECT_ID", 22));
        when(kepware.post(eq("/config/v1/project/channels/NewCh/devices/DEV_SN200/tags"), anyString())).thenReturn(Map.of("PROJECT_ID", 33));
        when(kepware.post(eq("/config/v1/project/_iot_gateway/mqtt_clients"), anyString()))
                .thenThrow(new RuntimeException("MQTT failed"));

        assertThrows(RuntimeException.class, () -> assetService.registerAsset(request));

        verify(kepware).delete("/config/v1/project/channels/NewCh/devices/DEV_SN200");
        verify(kepware).delete("/config/v1/project/channels/NewCh");
    }

    @Test
    void updateAsset_editsRenamesAddsRemovesTagsAndUpdatesMqtt() {
        DeviceEntity device = new DeviceEntity();
        device.setSeriesNumber("SN300");
        device.setChannelName("CH_SN300_1111");
        device.setName("DEV_SN300");
        device.setDriver("Modbus TCP/IP Ethernet");
        device.setModel(0);
        device.setDeviceIdString("<127.0.0.1>.1");
        device.setScanRateMs(1000);
        device.setConnectionTimeoutSeconds(3);
        device.setRequestTimeoutMilliseconds(1000);
        device.setRetryAttempts(3);
        device.setSyncStatus("SYNCED");

        SignalMasterEntity sigTemp = new SignalMasterEntity();
        sigTemp.setSignalName("Temp");
        sigTemp.setTagPath("CH_SN300_1111.DEV_SN300.Temp");
        sigTemp.setTagAddress("400001");
        sigTemp.setKepwareDataType(8);
        sigTemp.setDataType("8");
        sigTemp.setEnabled(true);
        device.addSignal(sigTemp);

        SignalMasterEntity sigOld = new SignalMasterEntity();
        sigOld.setSignalName("OldTag");
        sigOld.setTagPath("CH_SN300_1111.DEV_SN300.OldTag");
        sigOld.setTagAddress("400002");
        sigOld.setEnabled(true);
        device.addSignal(sigOld);

        SignalMasterEntity sigRemove = new SignalMasterEntity();
        sigRemove.setSignalName("DropTag");
        sigRemove.setTagPath("CH_SN300_1111.DEV_SN300.DropTag");
        sigRemove.setTagAddress("400003");
        sigRemove.setEnabled(true);
        device.addSignal(sigRemove);

        when(deviceRepository.findBySeriesNumber("SN300")).thenReturn(Optional.of(device));
        when(deviceRepository.save(any(DeviceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // Existing Kepware lookups
        when(kepware.get("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300"))
                .thenReturn(Map.of("PROJECT_ID", 200));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300"))
                .thenReturn(Map.of("PROJECT_ID", 300));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items"))
                .thenReturn(List.of(
                        Map.of(
                                "PROJECT_ID", 501,
                                "common.ALLTYPES_NAME", "CH_SN300_1111_DEV_SN300_DropTag",
                                "iot_gateway.IOT_ITEM_SERVER_TAG", "CH_SN300_1111.DEV_SN300.DropTag"),
                        Map.of(
                                "PROJECT_ID", 502,
                                "common.ALLTYPES_NAME", "CH_SN300_1111_DEV_SN300_Temp",
                                "iot_gateway.IOT_ITEM_SERVER_TAG", "CH_SN300_1111.DEV_SN300.Temp"),
                        Map.of(
                                "PROJECT_ID", 503,
                                "common.ALLTYPES_NAME", "CH_SN300_1111_DEV_SN300_OldTag",
                                "iot_gateway.IOT_ITEM_SERVER_TAG", "CH_SN300_1111.DEV_SN300.OldTag")));

        when(kepware.get("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/DropTag"))
                .thenReturn(Map.of("PROJECT_ID", 401));
        when(kepware.get("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/Temp"))
                .thenReturn(Map.of("PROJECT_ID", 402));
        when(kepware.get("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/OldTag"))
                .thenReturn(Map.of("PROJECT_ID", 403));
        when(kepware.get("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/NewTag"))
                .thenThrow(notFound("/tags/NewTag"));

        AssetDTO update = new AssetDTO();
        update.setDescription("Updated pump");
        update.setIpAddress("10.0.0.5");

        AssetDTO.MqttDTO mqtt = new AssetDTO.MqttDTO();
        mqtt.setTopic("iotgateway/custom/SN300");
        mqtt.setPublishType(0);
        mqtt.setRateMs(2000L);
        update.setMqtt(mqtt);

        update.setRemoveTags(List.of("DropTag"));

        AssetDTO.TagDTO editTemp = new AssetDTO.TagDTO();
        editTemp.setName("Temp");
        editTemp.setAddress("400010");

        AssetDTO.TagDTO renameTag = new AssetDTO.TagDTO();
        renameTag.setOldName("OldTag");
        renameTag.setName("RenamedTag");

        AssetDTO.TagDTO addNew = new AssetDTO.TagDTO();
        addNew.setName("NewTag");
        addNew.setAddress("400020");
        addNew.setDataType(5);

        update.setTags(List.of(editTemp, renameTag, addNew));

        DeviceResponse response = assetService.updateAsset("SN300", update);

        assertEquals("Updated pump", response.description());
        assertEquals("<10.0.0.5>.1", response.deviceIdString());
        assertFalse(sigRemove.isEnabled());
        assertEquals("DELETED", sigRemove.getSyncStatus());
        assertEquals("400010", sigTemp.getTagAddress());
        assertEquals(8, sigTemp.getKepwareDataType()); // preserved untouched field
        assertEquals("RenamedTag", sigOld.getSignalName());
        assertEquals("CH_SN300_1111.DEV_SN300.RenamedTag", sigOld.getTagPath());
        assertEquals(3, response.tagPaths().size());

        // Verify Kepware calls
        verify(kepware).put(eq("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300"), anyString());
        verify(kepware).put(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300"), anyString());
        verify(kepware).delete("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/DropTag");
        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items/CH_SN300_1111_DEV_SN300_DropTag");
        verify(kepware).put(eq("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/Temp"),
                argThat(json -> json.contains("\"servermain.TAG_ADDRESS\":\"400010\"")
                        && !json.contains("oldName")));
        verify(kepware).put(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items/CH_SN300_1111_DEV_SN300_Temp"), anyString());
        verify(kepware, never()).post(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items"),
                argThat(json -> json.contains("CH_SN300_1111.DEV_SN300.Temp")));
        verify(kepware).put(eq("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags/OldTag"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"RenamedTag\"")));
        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items/CH_SN300_1111_DEV_SN300_OldTag");
        verify(kepware).post(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"SN300_RenamedTag\"")));
        verify(kepware).post(eq("/config/v1/project/channels/CH_SN300_1111/devices/DEV_SN300/tags"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"NewTag\"")));
        verify(kepware).post(eq("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN300/iot_items"),
                argThat(json -> json.contains("\"common.ALLTYPES_NAME\":\"SN300_NewTag\"")));
    }

    @Test
    void deleteAsset_deletesChannelWhenNoOtherDevicesRemain() {
        DeviceEntity device = new DeviceEntity();
        device.setSeriesNumber("SN400");
        device.setChannelName("CH_SN400_1234");
        device.setName("DEV_SN400");

        ChannelEntity channel = new ChannelEntity();
        channel.setName("CH_SN400_1234");

        when(deviceRepository.findBySeriesNumber("SN400")).thenReturn(Optional.of(device));
        when(deviceRepository.existsByChannelName("CH_SN400_1234")).thenReturn(false);
        when(channelRepository.findByName("CH_SN400_1234")).thenReturn(Optional.of(channel));
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN400"))
                .thenReturn(Map.of("PROJECT_ID", 1));
        when(kepware.get("/config/v1/project/channels/CH_SN400_1234/devices/DEV_SN400"))
                .thenReturn(Map.of("PROJECT_ID", 2));
        when(kepware.get("/config/v1/project/channels/CH_SN400_1234/devices"))
                .thenReturn(List.of());
        when(kepware.get("/config/v1/project/channels/CH_SN400_1234"))
                .thenReturn(Map.of("PROJECT_ID", 3));

        assetService.deleteAsset("SN400");

        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN400");
        verify(kepware).delete("/config/v1/project/channels/CH_SN400_1234/devices/DEV_SN400");
        verify(deviceRepository).delete(device);
        verify(kepware).delete("/config/v1/project/channels/CH_SN400_1234");
        verify(channelRepository).delete(channel);
    }

    @Test
    void deleteAsset_keepsChannelWhenOtherDevicesRemain() {
        DeviceEntity device = new DeviceEntity();
        device.setSeriesNumber("SN401");
        device.setChannelName("SharedCh");
        device.setName("DEV_SN401");

        when(deviceRepository.findBySeriesNumber("SN401")).thenReturn(Optional.of(device));
        when(deviceRepository.existsByChannelName("SharedCh")).thenReturn(true);
        when(kepware.get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN401"))
                .thenReturn(Map.of("PROJECT_ID", 1));
        when(kepware.get("/config/v1/project/channels/SharedCh/devices/DEV_SN401"))
                .thenReturn(Map.of("PROJECT_ID", 2));

        assetService.deleteAsset("SN401");

        verify(kepware).delete("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN401");
        verify(kepware).delete("/config/v1/project/channels/SharedCh/devices/DEV_SN401");
        verify(deviceRepository).delete(device);
        verify(kepware, never()).delete("/config/v1/project/channels/SharedCh");
        verify(channelRepository, never()).delete(any());
    }

    @Test
    void assetDto_supportsJsonAliases() {
        String json = """
                {
                  "seriesNumber": "SN500",
                  "assetCode": "Pump05",
                  "tags": [
                    {
                      "common.ALLTYPES_NAME": "Flow",
                      "servermain.TAG_ADDRESS": "400100",
                      "servermain.TAG_DATA_TYPE": 8
                    }
                  ]
                }
                """;
        AssetDTO dto = objectMapper.readValue(json, AssetDTO.class);
        assertEquals("SN500", dto.getSeriesNumber());
        assertEquals("Pump05", dto.getDeviceName());
        assertEquals(1, dto.getTags().size());
        assertEquals("Flow", dto.getTags().get(0).getName());
        assertEquals("400100", dto.getTags().get(0).getAddress());
        assertEquals(8, dto.getTags().get(0).getDataType());
    }

    @Test
    void registerAndUpdateAsset_delegatesGroupsToSignalGroupService() {
        AssetDTO createReq = new AssetDTO();
        createReq.setSeriesNumber("SN600");
        createReq.setChannelName("Ch600");

        SignalGroupDTO groupDto = new SignalGroupDTO();
        groupDto.setGroupName("Motor");
        AssetDTO.TagDTO speed = new AssetDTO.TagDTO();
        speed.setName("Speed");
        speed.setAddress("400001");
        groupDto.setSignals(List.of(speed));
        createReq.setGroups(List.of(groupDto));

        when(deviceRepository.existsBySeriesNumber("SN600")).thenReturn(false);
        when(deviceRepository.existsByChannelNameAndName("Ch600", "DEV_SN600")).thenReturn(false);
        when(channelRepository.findByName("Ch600")).thenReturn(Optional.empty());
        doAnswer(inv -> {
            throw notFound(inv.getArgument(0));
        }).when(kepware).get(anyString());
        when(kepware.post(anyString(), anyString())).thenReturn(Map.of("PROJECT_ID", 1));
        when(channelRepository.save(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(deviceRepository.save(any(DeviceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assetService.registerAsset(createReq);

        verify(signalGroupService).createGroupForDevice(any(DeviceEntity.class), eq(groupDto));

        DeviceEntity existing = new DeviceEntity();
        existing.setId(java.util.UUID.randomUUID());
        existing.setSeriesNumber("SN600");
        existing.setChannelName("Ch600");
        existing.setName("DEV_SN600");
        when(deviceRepository.findBySeriesNumber("SN600")).thenReturn(Optional.of(existing));
        doReturn(Map.of("PROJECT_ID", 2))
                .when(kepware).get("/config/v1/project/_iot_gateway/mqtt_clients/MQTT_SN600");
        when(signalGroupRepository.existsByDeviceIdAndGroupName(existing.getId(), "Motor")).thenReturn(true);

        SignalGroupEntity groupEntity = new SignalGroupEntity();
        groupEntity.setGroupName("Motor");
        when(signalGroupRepository.findByDeviceIdOrderByGroupNameAsc(existing.getId()))
                .thenReturn(List.of(groupEntity));

        AssetDTO updateReq = new AssetDTO();
        updateReq.setGroups(List.of(groupDto));
        updateReq.setRemoveGroups(List.of("OldGroup"));

        DeviceResponse updated = assetService.updateAsset("SN600", updateReq);

        verify(signalGroupService).deleteGroupForDevice(existing, "OldGroup");
        verify(signalGroupService).updateGroupForDevice(existing, "Motor", groupDto);
        assertEquals(List.of("Motor"), updated.groupNames());
    }
}
