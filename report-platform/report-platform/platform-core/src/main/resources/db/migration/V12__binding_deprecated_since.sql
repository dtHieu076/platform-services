-- =============================================================================
-- V12__binding_deprecated_since.sql  (EP-002 · US-012 S3)
--   Thêm deprecated_since_version cho report_definition_parameter_binding.
--   NULL = field còn dùng; số = version bắt đầu deprecated (US-012 S3/S4/S5/S6).
--   Chạy sau V11__definition_status.
-- =============================================================================
ALTER TABLE report_definition_parameter_binding
    ADD COLUMN deprecated_since_version INTEGER;
