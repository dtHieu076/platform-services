-- =============================================================================
-- V8__definition_binding_declared_type.sql  (EP-002 · US-042 S4)
--   Thêm cột declared_type cho report_definition_parameter_binding để cross-check
--   kiểu dữ liệu schema (Definition) với param JRXML (template). NULLABLE:
--   binding cũ không có type => bỏ qua check kiểu (backward-compatible).
--   Chạy sau V7__template_version_test_render.
-- =============================================================================
ALTER TABLE report_definition_parameter_binding
    ADD COLUMN declared_type VARCHAR(16);
