-- =============================================================================
-- V7__template_version_test_render.sql  (EP-002 · US-008 + US-009 S2/S6)
--   (1) Thêm cột last_test_render_at cho report_template_version (mốc test render OK).
--   (2) Seed policy REQUIRE_TEST_RENDER_BEFORE_PUBLISH = 'false' vào platform_config
--       (đọc runtime qua PlatformConfigTemplatePublishPolicyAdapter, fallback false).
--   Chạy sau V6__template_status.
-- =============================================================================
ALTER TABLE report_template_version
    ADD COLUMN last_test_render_at TIMESTAMPTZ;

INSERT INTO platform_config (id, config_key, config_value, value_type, description)
VALUES (gen_random_uuid(), 'template.require_test_render_before_publish', 'false', 'BOOLEAN',
        'US-009 S6: bắt buộc test render thành công trước khi publish template version')
ON CONFLICT (config_key) DO NOTHING;
