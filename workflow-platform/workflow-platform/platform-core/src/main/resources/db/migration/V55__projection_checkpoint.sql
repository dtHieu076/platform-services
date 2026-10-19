-- ============================================================
-- V56: Projection recovery support
-- ============================================================
-- Bổ sung cột `projected_at` cho mọi bảng projection để
-- ProjectionRecoveryService biết record nào đã sync, record nào chưa.
-- ============================================================

ALTER TABLE job_projection           ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;
ALTER TABLE process_instance_projection ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;
ALTER TABLE incident_projection      ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;
ALTER TABLE user_task_projection     ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;
ALTER TABLE element_instance_projection ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;
ALTER TABLE variable_projection      ADD COLUMN IF NOT EXISTS projected_at TIMESTAMPTZ;

-- Backfill để tránh NULL khi scan lần đầu
UPDATE job_projection           SET projected_at = now() WHERE projected_at IS NULL;
UPDATE process_instance_projection SET projected_at = now() WHERE projected_at IS NULL;
UPDATE incident_projection      SET projected_at = now() WHERE projected_at IS NULL;
UPDATE user_task_projection     SET projected_at = now() WHERE projected_at IS NULL;
UPDATE element_instance_projection SET projected_at = now() WHERE projected_at IS NULL;
UPDATE variable_projection      SET projected_at = now() WHERE projected_at IS NULL;

ALTER TABLE job_projection           ALTER COLUMN projected_at SET NOT NULL;
ALTER TABLE process_instance_projection ALTER COLUMN projected_at SET NOT NULL;
ALTER TABLE incident_projection      ALTER COLUMN projected_at SET NOT NULL;
ALTER TABLE user_task_projection     ALTER COLUMN projected_at SET NOT NULL;
ALTER TABLE element_instance_projection ALTER COLUMN projected_at SET NOT NULL;
ALTER TABLE variable_projection      ALTER COLUMN projected_at SET NOT NULL;