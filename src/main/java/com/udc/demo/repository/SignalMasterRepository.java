package com.udc.demo.repository;

import com.udc.demo.entity.SignalMasterEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SignalMasterRepository extends JpaRepository<SignalMasterEntity, UUID> {
    Optional<SignalMasterEntity> findByTagPath(String tagPath);

    List<SignalMasterEntity> findByDeviceId(UUID deviceId);

    List<SignalMasterEntity> findBySignalGroupId(UUID signalGroupId);

    List<SignalMasterEntity> findAllByIdIn(
            Iterable<UUID> ids
    );
}
