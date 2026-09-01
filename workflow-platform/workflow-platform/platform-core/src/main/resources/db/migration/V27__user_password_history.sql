-- =========================================================================
-- V27: Bổ sung Schema quản lý Lịch sử Mật khẩu Người dùng (Password History - UC-UR-12 / US-055 S4)
-- =========================================================================

CREATE TABLE IF NOT EXISTS user_password_history (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Chỉ mục tối ưu hóa truy vấn các mật khẩu gần nhất của một người dùng
CREATE INDEX IF NOT EXISTS idx_uph_user_created ON user_password_history (user_id, created_at DESC);
