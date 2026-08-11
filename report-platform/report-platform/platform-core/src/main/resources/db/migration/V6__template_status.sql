-- =============================================================================
-- V6__template_status.sql  (EP-002 · US-047)
--   Thêm vòng đời status cho report_template: ACTIVE / INACTIVE / ARCHIVED.
--   Backfill mọi template hiện có = 'ACTIVE'. Chạy sau V5__template_versioning.
-- =============================================================================
ALTER TABLE report_template
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';

CREATE INDEX idx_template_status ON report_template (status);
