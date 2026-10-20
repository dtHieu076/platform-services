-- V58: Sửa bug dedup — chỉ dedup request đã được PROCESSED thành công.
--
-- Bug cũ: 401/403/429 cũng bị lưu với dedup_key. Khi PayOS retry cùng body
-- (sau khi user fix key), hệ thống coi là "duplicated" → 200 OK nhưng KHÔNG
-- trigger workflow. Việc này khiến quy trình không bao giờ chạy dù key đã đúng.
--
-- Fix:
--   1. Rebuild unique index chỉ áp dụng cho status = 'processed'.
--   2. App layer chỉ dedup khi status = 'processed'.
--      Rejected/processing_failed → cho phép retry với cùng body.

-- 1. Drop unique index cũ (áp dụng cho mọi status)
DROP INDEX IF EXISTS uq_we_endpoint_dedup;

-- 2. Unique index mới — chỉ dedup khi request đã xử lý thành công
CREATE UNIQUE INDEX uq_we_endpoint_dedup_processed
    ON webhook_events (endpoint_id, dedup_key)
    WHERE dedup_key IS NOT NULL
      AND status = 'processed';

-- 3. Index phụ để lookup nhanh theo status (dùng cho existsBy...AndStatus)
CREATE INDEX IF NOT EXISTS idx_we_endpoint_dedup_status
    ON webhook_events (endpoint_id, dedup_key, status)
    WHERE dedup_key IS NOT NULL;

-- Đánh dấu các row rejected/processing_failed cũ là "superseded"
-- để dễ filter trong event log, không ảnh hưởng logic dedup.
-- Không xóa dedup_key để giữ audit trail.
COMMENT ON COLUMN webhook_events.dedup_key IS
    'SHA-256 của raw body. Unique chỉ khi status = processed. '
    'Rejected/processing_failed được phép trùng để retry PayOS hoạt động.';