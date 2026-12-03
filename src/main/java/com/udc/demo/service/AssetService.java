package com.udc.demo.service;

import com.udc.demo.dto.AssetRequest;
import com.udc.demo.dto.CreateDeviceRequest;
import com.udc.demo.dto.DeviceResponse;
import com.udc.demo.dto.UpdateDeviceRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AssetService {

    private final DeviceService deviceService;

    public DeviceResponse registerAsset(
            AssetRequest asset)
            throws Exception {

        CreateDeviceRequest request =
                new CreateDeviceRequest();

        request.setName(
                asset.getAssetCode());

        request.setDescription(
                asset.getDescription());

        request.setDriver(
                "Modbus TCP/IP Ethernet");

        request.setModel(0);

        request.setDeviceIdString(
                "<"
                        + asset.getIpAddress()
                        + ">.1");

        request.setScanRateMs(
                1000);

        request.setConnectionTimeoutSeconds(
                3);

        request.setRequestTimeoutMilliseconds(
                3000);

        request.setRetryAttempts(
                3);

        request.setTags(
                asset.getTags());

        return deviceService.createDevice(
                asset.getChannelName(),
                request);
    }

    public DeviceResponse updateAsset(
            String assetCode,
            AssetRequest asset)
            throws Exception {

        UpdateDeviceRequest request =
                new UpdateDeviceRequest();

        request.addProperty(
                "common.ALLTYPES_DESCRIPTION",
                asset.getDescription());

        request.addProperty(
                "servermain.DEVICE_ID_STRING",
                "<"
                        + asset.getIpAddress()
                        + ">.1");

        return deviceService.updateDevice(
                asset.getChannelName(),
                assetCode,
                request);
    }

    public void deleteAsset(
            String channelName,
            String assetCode) {

        deviceService.deleteDevice(
                channelName,
                assetCode);
    }
}