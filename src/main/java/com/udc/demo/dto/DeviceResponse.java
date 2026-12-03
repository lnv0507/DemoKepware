package com.udc.demo.dto;

import java.time.Instant;
import java.util.UUID;

public record DeviceResponse(
        UUID id,
        String channelName,
        String name,
        String description,
        String driver,
        Integer model,
        String deviceIdString,
        Integer scanRateMs,
        Integer connectionTimeoutSeconds,
        Integer requestTimeoutMilliseconds,
        Integer retryAttempts,
        String kepwareProjectId,
        String syncStatus,
        String syncError,
        Instant createdAt,
        Instant updatedAt) {
}
