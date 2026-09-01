-- =========================================================================
-- V26: Bổ sung Schema quản lý Danh sách Đen Thu hồi Token (Blacklist / UC-UR-13 / US-057)
-- =========================================================================

CREATE TABLE IF NOT EXISTS revoked_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token_hash  VARCHAR(64)  NOT NULL,
    jti         VARCHAR(255),
    user_id     UUID         REFERENCES users(id),
    revoked_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expiry_at   TIMESTAMPTZ  NOT NULL
);

-- Index tối ưu hóa kiểm tra nhanh trạng thái thu hồi của token trong JwtAuthenticationFilter & Handler
CREATE UNIQUE INDEX IF NOT EXISTS uq_revoked_tokens_hash ON revoked_tokens (token_hash);
CREATE INDEX IF NOT EXISTS idx_revoked_tokens_user ON revoked_tokens (user_id);
-- Index tối ưu hóa cho Cronjob định kỳ dọn dẹp các token đã quá hạn
CREATE INDEX IF NOT EXISTS idx_revoked_tokens_expiry ON revoked_tokens (expiry_at);