package com.udc.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "signal_reading")
@Getter @Setter @NoArgsConstructor
public class SignalReadingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "signal_id", nullable = false)
    private SignalMasterEntity signal;

    @Column(name = "message_id", nullable = false, unique = true)
    private String messageId;

    @Column(name = "source_timestamp", nullable = false)
    private Instant sourceTimestamp;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "value_text", length = 2000)
    private String valueText;

    @Column(name = "value_numeric")
    private Double valueNumeric;

    @Column(nullable = false, length = 50)
    private String quality;

    @Column(name = "mqtt_topic", nullable = false, length = 500)
    private String mqttTopic;

    @Column(name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;

    @Column(name = "batch_id")
    private UUID batchId;

    @Column(name = "publish_mode", length = 30)
    private String publishMode;
}
