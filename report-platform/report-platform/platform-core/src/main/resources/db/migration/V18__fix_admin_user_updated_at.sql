-- V18__fix_admin_user_updated_at.sql

ALTER TABLE admin_user
ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;

UPDATE admin_user
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE admin_user
ALTER COLUMN updated_at SET NOT NULL;