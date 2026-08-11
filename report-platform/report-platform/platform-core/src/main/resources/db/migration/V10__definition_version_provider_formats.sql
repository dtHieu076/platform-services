-- =============================================================================
-- V10__definition_version_provider_formats.sql  (EP-002 · US-011a)
--   Thêm cấu hình cấp version cho report_definition_version:
--     provider_id       (nullable — US-011 S4)
--     supported_formats (CSV, NOT NULL, default 'PDF' backfill hàng cũ — US-011 S7)
--     default_format    (NOT NULL, default 'PDF' — US-011 S6)
--   Chạy sau V9__definition_strict_binding.
-- =============================================================================
ALTER TABLE report_definition_version
    ADD COLUMN provider_id UUID;

ALTER TABLE report_definition_version
    ADD COLUMN supported_formats VARCHAR(128) NOT NULL DEFAULT 'PDF';

ALTER TABLE report_definition_version
    ADD COLUMN default_format VARCHAR(16) NOT NULL DEFAULT 'PDF';

CREATE INDEX idx_reportdefver_provider ON report_definition_version (provider_id);
