-- V43: Bổ sung cột created_at cho background_job_items.
-- Entity BackgroundJobItemEntity khai báo @CreationTimestamp trên createdAt,
-- nhưng migration V17 chưa tạo cột này. Backfill = processed_at để có giá trị
-- hợp lý cho các row cũ.

ALTER TABLE background_job_items
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ;

UPDATE background_job_items
SET created_at = processed_at
WHERE created_at IS NULL;

ALTER TABLE background_job_items
    ALTER COLUMN created_at SET DEFAULT now(),
    ALTER COLUMN created_at SET NOT NULL;