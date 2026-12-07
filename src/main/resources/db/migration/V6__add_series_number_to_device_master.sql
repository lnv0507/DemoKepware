ALTER TABLE device_master ADD COLUMN IF NOT EXISTS series_number VARCHAR(255);
CREATE UNIQUE INDEX IF NOT EXISTS uk_device_series_number ON device_master(series_number);
