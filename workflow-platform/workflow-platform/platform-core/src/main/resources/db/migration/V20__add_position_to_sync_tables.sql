-- V20: Bổ sung cột position cho cơ chế Idempotent UPSERT theo Zeebe Webhook.
-- Cột position dùng cho WHERE existing.position < EXCLUDED.position
-- để chống ghi đè record cũ khi Zeebe replay hoặc reorder event.

ALTER TABLE process_instances
    ADD COLUMN IF NOT EXISTS position BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE process_instance_elements
    ADD COLUMN IF NOT EXISTS position BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE process_instance_variables
    ADD COLUMN IF NOT EXISTS position BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE jobs
    ADD COLUMN IF NOT EXISTS position BIGINT DEFAULT 0 NOT NULL;

ALTER TABLE incidents
    ADD COLUMN IF NOT EXISTS position BIGINT DEFAULT 0 NOT NULL;
