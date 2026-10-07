-- V37__service_credential_secret_reference.sql
-- Chuyển service_credentials từ lưu secret_hash (SHA-256) sang secret_reference (opaque),
-- theo UC-SM-02 / US-091 / BR-055/056/057.
--
-- Lưu ý: migration này KHÔNG backfill credential cũ. Mọi credential đang tồn tại
-- với secret_hash sẽ không còn dùng được và phải được cấp lại.

-- 1. Bảng lưu blob secret của Local Secret Store Adapter.
CREATE TABLE IF NOT EXISTS service_credential_secret_blobs (
    reference       VARCHAR(64)  PRIMARY KEY,
    encrypted_blob  TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Thêm cột secret_reference vào service_credentials.
ALTER TABLE service_credentials
    ADD COLUMN IF NOT EXISTS secret_reference VARCHAR(64);

-- 3. Drop cột secret_hash (không còn dùng).
ALTER TABLE service_credentials
    DROP COLUMN IF EXISTS secret_hash;

-- 4. Đặt NOT NULL cho secret_reference.
ALTER TABLE service_credentials
    ALTER COLUMN secret_reference SET NOT NULL;