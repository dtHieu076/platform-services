-- V77: Bổ sung cột `name` bị thiếu trong V76.
-- Entity OutboundWebhookEndpointEntity yêu cầu cột `name` (NOT NULL),
-- nhưng bảng gốc webhook_subscriptions (V12) chưa bao giờ có cột này,
-- và V76 khi rename bảng đã không thêm cột name.

ALTER TABLE outbound_webhook_endpoints
    ADD COLUMN IF NOT EXISTS name VARCHAR(255);

-- Backfill cho các row cũ (nếu có) từ target_url để tránh NOT NULL violation.
UPDATE outbound_webhook_endpoints
SET name = COALESCE(
    NULLIF(TRIM(SUBSTRING(target_url FROM 'https?://([^/]+)')), ''),
    'Unnamed Endpoint'
) || ' #' || SUBSTRING(id::text, 1, 8)
WHERE name IS NULL;

ALTER TABLE outbound_webhook_endpoints
    ALTER COLUMN name SET NOT NULL;

COMMENT ON COLUMN outbound_webhook_endpoints.name IS
    'Tên hiển thị của kênh nhận. Bắt buộc, tối đa 255 ký tự (validate ở entity).';