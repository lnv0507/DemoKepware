package com.udc.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "signal_master")
@Getter @Setter @NoArgsConstructor
public class SignalMasterEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private DeviceEntity device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "signal_group_id")
    private SignalGroupEntity signalGroup;

    @Column(name = "tag_path", nullable = false, unique = true, length = 500)
    private String tagPath;

    @Column(name = "signal_name", nullable = false)
    private String signalName;

    @Column(name = "data_type", length = 50)
    private String dataType;

    @Column(length = 50)
    private String unit;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "last_quality", length = 50)
    private String lastQuality;

    @Column(name = "last_value_text", length = 2000)
    private String lastValueText;

    @Column(name = "last_value_numeric")
    private Double lastValueNumeric;

    @Column(name = "last_source_timestamp")
    private Instant lastSourceTimestamp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(nullable = false, length = 1000)
    private String description = "";

    @Column(name = "tag_address", length = 255)
    private String tagAddress;

    @Column(name = "kepware_data_type")
    private Integer kepwareDataType;

    @Column(name = "read_write_access")
    private Integer readWriteAccess = 0;

    @Column(name = "scan_rate_milliseconds")
    private Integer scanRateMilliseconds = 1000;

    @Column(name = "sync_status", nullable = false, length = 30)
    private String syncStatus = "SYNCED";

    @Column(name = "sync_error", length = 2000)
    private String syncError;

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
