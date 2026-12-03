CREATE TABLE channel_master (

                                id UUID PRIMARY KEY,

                                channel_name VARCHAR(255) NOT NULL,

                                description VARCHAR(1000) NOT NULL DEFAULT '',

                                driver VARCHAR(255) NOT NULL,

                                kepware_project_id VARCHAR(255),

                                sync_status VARCHAR(30) NOT NULL,

                                sync_error VARCHAR(2000),

                                created_at TIMESTAMPTZ NOT NULL,

                                updated_at TIMESTAMPTZ NOT NULL,

                                CONSTRAINT uk_channel_name
                                    UNIQUE(channel_name)
);

CREATE INDEX idx_channel_name
    ON channel_master(channel_name);