package com.udc.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "signal_group_master")
@Getter
@Setter
@NoArgsConstructor
public class SignalGroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    private DeviceEntity device;

    private String groupName;

    private String description;

    private Instant createdAt;

    private Instant updatedAt;
}