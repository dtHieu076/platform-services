-- V17: Bo sung cac cot du lieu nghiep vu cho viec phuc hoi va quyet dinh kenh
ALTER TABLE report_job ADD COLUMN IF NOT EXISTS resolved_data_payload JSONB;

ALTER TABLE report_definition_version 
ADD COLUMN IF NOT EXISTS template_complexity VARCHAR(8) DEFAULT 'MEDIUM',
ADD COLUMN IF NOT EXISTS sub_report_count INT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_report_job_waiting_push ON report_job (correlation_id, status) 
WHERE status = 'RESOLVING_DATA';