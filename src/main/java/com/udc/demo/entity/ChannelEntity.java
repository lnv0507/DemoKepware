package com.udc.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "channel_master",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_channel_name",
                columnNames = "channel_name"))
@Getter
@Setter
@NoArgsConstructor
public class ChannelEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "channel_name")
    private String name;

    private String description;

    private String driver;

    @Column(name = "kepware_project_id")
    private String kepwareProjectId;

    @Column(name = "sync_status")
    private String syncStatus;

    @Column(name = "sync_error")
    private String syncError;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}