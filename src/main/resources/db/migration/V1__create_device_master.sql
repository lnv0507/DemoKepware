CREATE TABLE device_master (
    id UUID PRIMARY KEY,
    channel_name VARCHAR(255) NOT NULL,
    device_name VARCHAR(255) NOT NULL,
    description VARCHAR(1000) NOT NULL DEFAULT '',
    driver VARCHAR(255) NOT NULL,
    model INTEGER NOT NULL,
    device_id_string VARCHAR(255) NOT NULL,
    scan_rate_ms INTEGER NOT NULL,
    connection_timeout_seconds INTEGER NOT NULL,
    request_timeout_milliseconds INTEGER NOT NULL,
    retry_attempts INTEGER NOT NULL,
    kepware_project_id VARCHAR(255),
    sync_status VARCHAR(30) NOT NULL,
    sync_error VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_device_channel_name UNIQUE(channel_name, device_name)
);
CREATE INDEX idx_device_channel ON device_master(channel_name);