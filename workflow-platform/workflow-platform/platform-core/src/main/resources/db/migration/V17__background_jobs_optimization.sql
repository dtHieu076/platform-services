-- =========================================================================
-- V17: Tối ưu hóa hiệu năng Background Job Progress & Xuất dữ liệu Log CSV
-- =========================================================================

-- 1. Bổ sung cột đếm số lượng thực thể đã xử lý trong lô (Bulk)
ALTER TABLE background_jobs ADD COLUMN IF NOT EXISTS processed_count INT NOT NULL DEFAULT 0;

-- 2. Tạo bảng lưu trữ nhật ký chi tiết xử lý từng thực thể (Item-level processing log)
CREATE TABLE IF NOT EXISTS background_job_items (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    background_job_id UUID NOT NULL,
    item_key          VARCHAR(255) NOT NULL, -- Ví dụ: instance_id
    status            VARCHAR(50) NOT NULL,  -- success | failed | skipped
    error_message     TEXT,
    processed_at      TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_bg_job_items_job FOREIGN KEY (background_job_id) REFERENCES background_jobs(id) ON DELETE CASCADE
);

-- 3. Tạo chỉ mục tối ưu hóa tốc độ truy vấn phục vụ việc stream xuất Log CSV
CREATE INDEX IF NOT EXISTS idx_bg_job_items_job_id_processed ON background_job_items (background_job_id, processed_at ASC);