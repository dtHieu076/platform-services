-- =============================================================================
-- V11__definition_status.sql  (EP-002 · US-011b · S5)
--   Thêm status BẬT/TẮT cho report_definition: ACTIVE / INACTIVE.
--   Backfill mọi definition hiện có = 'ACTIVE'. Chạy sau V10.
-- =============================================================================
ALTER TABLE report_definition
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';

CREATE INDEX idx_reportdef_status ON report_definition (status);
