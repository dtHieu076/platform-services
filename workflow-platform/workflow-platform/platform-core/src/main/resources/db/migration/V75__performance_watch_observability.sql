-- V75: Performance Watch observability layer
--
-- Mục tiêu người dùng: thay vì trang trống không rõ lý do, user thấy:
--   - Lần check cuối: X phút trước
--   - Đang theo dõi N elements (bao gồm cả element đang "học thói quen")
--   - Element nào đang ANOMALY / OK / LEARNING / STALE
--
-- Ba thay đổi:
--   1. Bảng performance_watch_runs — audit trail mỗi watch cycle
--   2. Cột performance_alert_config trên selfhealing_environment_configs
--      để user tự cấu hình "muốn nhận cảnh báo qua đâu"
--   3. Index cho watchlist query (group by element trên stat_buckets)
--
-- Không FK tới users — theo pattern V59/V64/V70/V71.

-- ============================================================
-- 1. performance_watch_runs — mỗi cycle là 1 row
-- ============================================================
CREATE TABLE performance_watch_runs (
    id                    UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    started_at            TIMESTAMPTZ  NOT NULL,
    completed_at          TIMESTAMPTZ,
    status                VARCHAR(16)  NOT NULL DEFAULT 'RUNNING',
    elements_scanned      INTEGER      NOT NULL DEFAULT 0,
    insights_created      INTEGER      NOT NULL DEFAULT 0,
    error_message         TEXT,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT chk_pwr_status
        CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED'))
);

-- Lấy run gần nhất cho /health banner
CREATE INDEX ix_performance_watch_runs_recent
    ON performance_watch_runs (started_at DESC);

-- Query dọn dẹp định kỳ (giữ 7 ngày)
CREATE INDEX ix_performance_watch_runs_created
    ON performance_watch_runs (created_at);

COMMENT ON TABLE performance_watch_runs IS
    'Audit trail mỗi watch cycle. Dùng cho /health endpoint (lastRunAt, nextRunAt).';
COMMENT ON COLUMN performance_watch_runs.status IS
    'RUNNING: đang chạy. COMPLETED: xong toàn bộ elements. '
    'FAILED: crash giữa chừng (error_message có thông tin).';


-- ============================================================
-- 2. Alert config cho người dùng — trên env config
-- ============================================================
-- Shape: {"enabled":true,"channels":["webhook"],"webhookIds":[],"minSeverity":"MEDIUM"}
ALTER TABLE selfhealing_environment_configs
    ADD COLUMN IF NOT EXISTS performance_alert_config JSONB NOT NULL DEFAULT '{}'::jsonb;

COMMENT ON COLUMN selfhealing_environment_configs.performance_alert_config IS
    'Config thông báo Performance Insight. '
    'enabled: bật/tắt notify. '
    'channels: ["webhook"] (mở rộng sau: email, slack). '
    'webhookIds: UUID của WebhookSubscription muốn notify. '
    'minSeverity: NEW | ACKNOWLEDGED (default NEW = mọi insight).';


-- ============================================================
-- 3. Index cho watchlist query
-- ============================================================
-- Query watchlist sẽ GROUP BY (process_definition_id, element_id, job_type),
-- đếm COUNT(*), MIN(bucket_start), MAX(bucket_start).
-- idx_sb_lookup hiện tại đã cover (pd, element, jobType, bucket_start DESC) —
-- tận dụng cho sort trong group nhưng GROUP BY vẫn scan.
-- Thêm index trên (pd, element, jobType) để tăng tốc MIN/MAX.
CREATE INDEX IF NOT EXISTS ix_stat_buckets_element_agg
    ON stat_buckets (process_definition_id, element_id, job_type, bucket_start);

-- ============================================================
-- 4. Cleanup job config — dọn watch_runs cũ hơn 7 ngày
-- ============================================================
-- (Được handle bởi PerformanceWatchRunCleaner bean — xem BE-11)
COMMENT ON INDEX ix_performance_watch_runs_created IS
    'Hỗ trợ cleanup job xóa run cũ hơn retention (default 7 ngày).';

ALTER TABLE performance_watch_runs
    ADD COLUMN IF NOT EXISTS elements_failed INTEGER NOT NULL DEFAULT 0;