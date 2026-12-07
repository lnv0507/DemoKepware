package com.udc.demo.repository;

import com.udc.demo.entity.DeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceRepository extends JpaRepository<DeviceEntity, UUID> {
    List<DeviceEntity> findByChannelNameOrderByNameAsc(String channelName);
    Optional<DeviceEntity> findByChannelNameAndName(String channelName, String name);
    boolean existsByChannelNameAndName(String channelName, String name);
    boolean existsByChannelName(String channelName);
    Optional<DeviceEntity> findBySeriesNumber(String seriesNumber);
    boolean existsBySeriesNumber(String seriesNumber);
    List<DeviceEntity> findAllByOrderByCreatedAtDesc();
}
