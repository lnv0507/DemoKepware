package com.udc.demo.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SignalGroupResponse(
        UUID id,
        String seriesNumber,
        String channelName,
        String deviceName,
        String groupName,
        String description,
        String mqttClientName,
        List<SignalItem> signals,
        Instant createdAt,
        Instant updatedAt) {

    public record SignalItem(
            UUID id,
            String name,
            String tagPath,
            String address,
            Integer dataType,
            Integer readWriteAccess,
            Integer scanRateMilliseconds,
            String description,
            boolean enabled) {
    }
}
