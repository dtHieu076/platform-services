-- V50: Hỗ trợ truy vấn metrics theo range (from/to/granularity).
-- Gộp V50/V51/V52 trong kế hoạch Service Detail Analytics - Phase 1 Backend.
--
-- 1. Bảng rollup hourly — phục vụ granularity=hour cho range ngắn.
-- 2. Index range query trên service_metrics_daily.
-- 3. Index failure breakdown theo topic (dùng cho Phase 2).

-- ============================================================
-- 1. Bảng service_metrics_hourly
-- ============================================================
CREATE TABLE IF NOT EXISTS service_metrics_hourly (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id      UUID          NOT NULL REFERENCES services(id) ON DELETE CASCADE,
    metric_hour     TIMESTAMPTZ   NOT NULL,
    total_jobs      BIGINT        NOT NULL DEFAULT 0,
    success_count   BIGINT        NOT NULL DEFAULT 0,
    failure_count   BIGINT        NOT NULL DEFAULT 0,
    p50_ms          INTEGER,
    p95_ms          INTEGER,
    p99_ms          INTEGER,
    avg_ms          INTEGER,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_service_metrics_hourly UNIQUE (service_id, metric_hour)
);

CREATE INDEX IF NOT EXISTS idx_service_metrics_hourly_service_hour
    ON service_metrics_hourly (service_id, metric_hour DESC);

-- ============================================================
-- 2. Index range query trên service_metrics_daily
-- ============================================================
-- Bảng đã có UNIQUE (service_id, metric_date) từ V46.
-- Bổ sung index DESC để sort nhanh khi kéo range dài.
CREATE INDEX IF NOT EXISTS idx_service_metrics_daily_service_date_desc
    ON service_metrics_daily (service_id, metric_date DESC);

-- ============================================================
-- 3. Index failure breakdown theo topic (dùng Phase 2)
-- ============================================================
CREATE INDEX IF NOT EXISTS idx_jobs_service_status_topic_completed
    ON jobs (locked_by_service_id, status, topic_name, completed_at DESC)
    WHERE completed_at IS NOT NULL;