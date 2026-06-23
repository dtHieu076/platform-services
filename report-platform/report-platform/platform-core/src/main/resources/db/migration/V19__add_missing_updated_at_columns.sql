-- =============================================================================
-- V19__add_missing_updated_at_columns.sql
-- Thêm cột updated_at (và cả created_at nếu thiếu) để đồng bộ với BaseEntity
-- =============================================================================

-- 1. audit_log
ALTER TABLE audit_log ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE audit_log SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE audit_log ALTER COLUMN updated_at SET NOT NULL;

-- 2. dead_letter_record
ALTER TABLE dead_letter_record ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE dead_letter_record SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE dead_letter_record ALTER COLUMN updated_at SET NOT NULL;

-- 3. incoming_data (Sửa lỗi thiếu created_at)
ALTER TABLE incoming_data ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT NOW();
UPDATE incoming_data SET created_at = NOW() WHERE created_at IS NULL;
ALTER TABLE incoming_data ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE incoming_data ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE incoming_data SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE incoming_data ALTER COLUMN updated_at SET NOT NULL;

-- 4. job_status_history
ALTER TABLE job_status_history ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE job_status_history SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE job_status_history ALTER COLUMN updated_at SET NOT NULL;

-- 5. report_definition_version
ALTER TABLE report_definition_version ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE report_definition_version SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE report_definition_version ALTER COLUMN updated_at SET NOT NULL;

-- 6. report_result
ALTER TABLE report_result ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE report_result SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE report_result ALTER COLUMN updated_at SET NOT NULL;

-- 7. report_share_permission
ALTER TABLE report_share_permission ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE report_share_permission SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE report_share_permission ALTER COLUMN updated_at SET NOT NULL;

-- 8. report_template
ALTER TABLE report_template ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE report_template SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE report_template ALTER COLUMN updated_at SET NOT NULL;

-- 9. retry_attempt (Sửa lỗi thiếu created_at phát sinh ở dòng 52)
ALTER TABLE retry_attempt ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT NOW();
UPDATE retry_attempt SET created_at = NOW() WHERE created_at IS NULL;
ALTER TABLE retry_attempt ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE retry_attempt ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;
UPDATE retry_attempt SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE retry_attempt ALTER COLUMN updated_at SET NOT NULL;