package com.udc.demo.repository;

import com.udc.demo.entity.SignalGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SignalGroupRepository
        extends JpaRepository<SignalGroupEntity, UUID> {

    List<SignalGroupEntity> findByDeviceId(
            UUID deviceId);

    List<SignalGroupEntity> findByDeviceIdOrderByGroupNameAsc(
            UUID deviceId);

    boolean existsByDeviceIdAndGroupName(
            UUID deviceId,
            String groupName);

    Optional<SignalGroupEntity>
    findByDeviceIdAndGroupName(
            UUID deviceId,
            String groupName);
}