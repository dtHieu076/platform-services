-- platform-core/src/main/resources/db/migration/V4__admin_lockout.sql
-- =============================================================================
-- V4__admin_lockout.sql — US-01 [BD-3]
--   (1) Thêm locked_until cho admin_user (auto-unlock tạm thời, thay LOCKED vĩnh viễn).
--   (2) Seed 2 khóa lockout vào platform_config (G2b — đọc runtime, không hard-code).
-- Chạy sau V3__tenant_optimistic_lock.
-- =============================================================================

ALTER TABLE admin_user
    ADD COLUMN locked_until TIMESTAMPTZ;

INSERT INTO platform_config (id, config_key, config_value, value_type, description)
VALUES (gen_random_uuid(), 'security.lockout.max_failed_attempts', '5', 'INTEGER',
        'Số lần đăng nhập sai tối đa trước khi khóa tạm (US-01/BD-3)')
ON CONFLICT (config_key) DO NOTHING;

INSERT INTO platform_config (id, config_key, config_value, value_type, description)
VALUES (gen_random_uuid(), 'security.lockout.duration_minutes', '15', 'INTEGER',
        'Thời gian khóa tạm tính bằng phút, auto-unlock sau khoảng này (US-01/BD-3)')
ON CONFLICT (config_key) DO NOTHING;