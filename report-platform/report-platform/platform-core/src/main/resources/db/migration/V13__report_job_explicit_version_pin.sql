-- =============================================================================
-- V13__report_job_explicit_version_pin.sql  (US-012 S2 · pin version · Cách A)
--   Đánh dấu job được tạo với Consumer CHỦ ĐỘNG pin version (true) hay dùng
--   PUBLISHED mặc định (false). Nguồn dữ liệu cho US-044 #1 (đếm pin chính xác).
--   Job cũ (trước tính năng pin) = false. Chạy sau V12.
-- =============================================================================
ALTER TABLE report_job
    ADD COLUMN explicit_version_pin BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX idx_job_version ON report_job (version_id);
