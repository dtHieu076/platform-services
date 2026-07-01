-- sync_checkpoints: last processed position of the Sync Consumer per Zeebe
-- Exporter partition, so the consumer can resume without losing or
-- duplicating records after a restart.
CREATE TABLE sync_checkpoints (
    partition_id            INTEGER PRIMARY KEY,
    last_record_position    BIGINT        NOT NULL,
    last_processed_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    consumer_instance       VARCHAR(255)
);
