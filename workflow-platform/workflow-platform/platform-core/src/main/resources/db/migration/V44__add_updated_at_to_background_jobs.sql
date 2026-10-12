-- V44: Bổ sung cột updated_at cho background_jobs.
-- Entity BackgroundJobEntity khai báo @UpdateTimestamp trên updatedAt,
-- nhưng migration V13 chưa tạo cột này. Backfill = created_at để có giá trị
-- hợp lý cho các row cũ (idempotent với IF NOT EXISTS).

ALTER TABLE background_jobs
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;

UPDATE background_jobs
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE background_jobs
    ALTER COLUMN updated_at SET DEFAULT now(),
    ALTER COLUMN updated_at SET NOT NULL;