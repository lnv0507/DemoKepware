package com.udc.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "device_master",
       uniqueConstraints = @UniqueConstraint(
           name = "uk_device_channel_name",
           columnNames = {"channel_name", "device_name"}))
@Getter
@Setter
@NoArgsConstructor
public class DeviceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "series_number", unique = true, length = 255)
    private String seriesNumber;

    @Column(name = "channel_name", nullable = false, length = 255)
    private String channelName;

    @Column(name = "device_name", nullable = false, length = 255)
    private String name;

    @Column(length = 1000)
    private String description = "";

    @Column(nullable = false, length = 255)
    private String driver;

    @Column(nullable = false)
    private Integer model;

    @Column(name = "device_id_string", nullable = false, length = 255)
    private String deviceIdString;

    @Column(name = "scan_rate_ms", nullable = false)
    private Integer scanRateMs;

    @Column(name = "connection_timeout_seconds", nullable = false)
    private Integer connectionTimeoutSeconds;

    @Column(name = "request_timeout_milliseconds", nullable = false)
    private Integer requestTimeoutMilliseconds;

    @Column(name = "retry_attempts", nullable = false)
    private Integer retryAttempts;

    @Column(name = "kepware_project_id", length = 255)
    private String kepwareProjectId;

    @Column(name = "sync_status", nullable = false, length = 30)
    private String syncStatus;

    @Column(name = "sync_error", length = 2000)
    private String syncError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "device", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SignalMasterEntity> signals = new ArrayList<>();

    public void addSignal(SignalMasterEntity signal) {
        signals.add(signal);
        signal.setDevice(this);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
