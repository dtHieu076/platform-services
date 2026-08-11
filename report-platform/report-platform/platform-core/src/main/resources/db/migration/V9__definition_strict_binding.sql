-- =============================================================================
-- V9__definition_strict_binding.sql  (EP-002 · US-042 S3)
--   Seed policy 'definition.strict_binding' = 'false' (mặc định SOFT theo spec:
--   field thừa -> cảnh báo + cho publish khi Admin xác nhận). Đổi 'true' để chặn cứng.
--   Chạy sau V8__definition_binding_declared_type.
-- =============================================================================
INSERT INTO platform_config (id, config_key, config_value, value_type, description)
VALUES (gen_random_uuid(), 'definition.strict_binding', 'false', 'BOOLEAN',
        'US-042 S3: true=chặn field thừa; false=cảnh báo mềm + cho publish khi xác nhận')
ON CONFLICT (config_key) DO NOTHING;
