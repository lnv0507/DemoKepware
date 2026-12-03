ALTER TABLE signal_master
    ADD COLUMN IF NOT EXISTS tag_address VARCHAR(255);

ALTER TABLE signal_master
    ADD COLUMN IF NOT EXISTS description VARCHAR(1000);

ALTER TABLE signal_master
    ADD COLUMN IF NOT EXISTS kepware_data_type INTEGER;

ALTER TABLE signal_master
    ADD COLUMN IF NOT EXISTS read_write_access INTEGER;

ALTER TABLE signal_master
    ADD COLUMN IF NOT EXISTS scan_rate_milliseconds INTEGER;

ALTER TABLE signal_reading
    ADD COLUMN IF NOT EXISTS batch_id UUID;

ALTER TABLE signal_reading
    ADD COLUMN IF NOT EXISTS publish_mode VARCHAR(30);

CREATE INDEX IF NOT EXISTS idx_signal_reading_batch
    ON signal_reading(batch_id);

CREATE INDEX IF NOT EXISTS idx_signal_reading_mode
    ON signal_reading(publish_mode);