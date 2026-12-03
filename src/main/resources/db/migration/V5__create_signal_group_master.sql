CREATE TABLE signal_group_master (

                                     id UUID PRIMARY KEY,

                                     device_id UUID NOT NULL
                                         REFERENCES device_master(id),

                                     group_name VARCHAR(255) NOT NULL,

                                     description VARCHAR(1000),

                                     created_at TIMESTAMPTZ NOT NULL,

                                     updated_at TIMESTAMPTZ NOT NULL,

                                     CONSTRAINT uk_signal_group
                                         UNIQUE(device_id, group_name)
);

ALTER TABLE signal_master
    ADD COLUMN signal_group_id UUID;

ALTER TABLE signal_master
    ADD CONSTRAINT fk_signal_group
        FOREIGN KEY(signal_group_id)
            REFERENCES signal_group_master(id);
