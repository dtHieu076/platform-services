-- =========================================================================
-- V25: Bổ sung Schema cho Quản trị Bảo mật & Xác thực nội bộ (UC-UR-10, US-053, US-056)
-- =========================================================================

-- 1. Bổ sung cờ cưỡng chế đổi mật khẩu vào bảng users (US-056 S3)
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT false;

-- 2. Bảng theo dõi các lần đăng nhập thất bại và kiểm soát Brute-force (US-053 S4)
CREATE TABLE IF NOT EXISTS login_failures (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email              VARCHAR(255) NOT NULL,
    ip_address         VARCHAR(45),
    failed_attempts    INTEGER      NOT NULL DEFAULT 0,
    first_failure_at   TIMESTAMPTZ,
    locked_until       TIMESTAMPTZ,

    CONSTRAINT uq_login_failures_email UNIQUE (email)
);

CREATE INDEX IF NOT EXISTS idx_login_failures_email ON login_failures (email);
CREATE INDEX IF NOT EXISTS idx_login_failures_locked_until ON login_failures (locked_until);