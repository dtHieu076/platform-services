-- =====================================================
-- V16: EP-004 Extensions - Satellite Service Management
-- =====================================================

-- 1. Bổ sung cột cấu hình giới hạn tải (US-031)
ALTER TABLE services ADD COLUMN IF NOT EXISTS max_concurrent_tasks INTEGER DEFAULT 10;
ALTER TABLE services ADD COLUMN IF NOT EXISTS max_tasks_per_second DECIMAL(10,2) DEFAULT 5.0;
ALTER TABLE services ADD COLUMN IF NOT EXISTS suspension_reason TEXT;

-- 2. Bảng lịch sử health check (US-030)
CREATE TABLE IF NOT EXISTS service_health_checks (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id    UUID         NOT NULL REFERENCES services(id) ON DELETE CASCADE,
    checked_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    method        VARCHAR(50)  NOT NULL, -- rest_heartbeat | kafka_probe
    success       BOOLEAN      NOT NULL,
    latency_ms    INTEGER      NOT NULL,
    error_detail  TEXT
);

-- 3. Index tối ưu real-time unique check (US-026)
CREATE UNIQUE INDEX IF NOT EXISTS uq_services_env_name_lower
  ON services (environment_id, LOWER(name))
  WHERE deleted_at IS NULL;

-- 4. Index tối ưu truy vấn lịch sử health check theo service
CREATE INDEX IF NOT EXISTS idx_shc_service_time
  ON service_health_checks (service_id, checked_at DESC);