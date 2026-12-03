CREATE TABLE IF NOT EXISTS signal_master (
    id UUID PRIMARY KEY,
    device_id UUID NOT NULL REFERENCES device_master(id) ON DELETE RESTRICT,
    tag_path VARCHAR(500) NOT NULL,
    signal_name VARCHAR(255) NOT NULL,
    data_type VARCHAR(50),
    unit VARCHAR(50),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_quality VARCHAR(50),
    last_value_text VARCHAR(2000),
    last_value_numeric DOUBLE PRECISION,
    last_source_timestamp TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_signal_master_tag_path UNIQUE(tag_path)
);

CREATE INDEX IF NOT EXISTS idx_signal_master_device
    ON signal_master(device_id);

CREATE TABLE IF NOT EXISTS signal_reading (
    id BIGSERIAL PRIMARY KEY,
    signal_id UUID NOT NULL REFERENCES signal_master(id) ON DELETE RESTRICT,
    message_id VARCHAR(255) NOT NULL,
    source_timestamp TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    value_text VARCHAR(2000),
    value_numeric DOUBLE PRECISION,
    quality VARCHAR(50) NOT NULL,
    mqtt_topic VARCHAR(500) NOT NULL,
    raw_payload TEXT,
    CONSTRAINT uk_signal_reading_message UNIQUE(message_id),
    CONSTRAINT ck_signal_reading_value
        CHECK (value_text IS NOT NULL OR value_numeric IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_signal_reading_signal_time
    ON signal_reading(signal_id, source_timestamp DESC);
