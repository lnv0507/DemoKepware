package com.udc.demo.repository;

import com.udc.demo.entity.ChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChannelRepository
        extends JpaRepository<ChannelEntity, UUID> {

    boolean existsByName(
            String name);

    Optional<ChannelEntity> findByName(
            String name);

    List<ChannelEntity> findAllByOrderByNameAsc();
}