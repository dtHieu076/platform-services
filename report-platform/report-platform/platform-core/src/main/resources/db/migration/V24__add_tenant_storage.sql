-- Path: report-platform/platform-core/src/main/resources/db/migration/V24__add_tenant_storage.sql

ALTER TABLE tenant
ADD COLUMN IF NOT EXISTS s3_bucket VARCHAR(255);

COMMENT ON COLUMN tenant.s3_bucket IS 'Tên S3 Bucket riêng biệt của Tenant (Sử dụng để lưu mẫu JRXML và kết quả in độc lập)';

-- 1. Xóa hai ràng buộc cũ kiểm tra kênh truyền (HTTP, KAFKA)
ALTER TABLE report_job DROP CONSTRAINT IF EXISTS ck_report_job_channel_requested;
ALTER TABLE report_job DROP CONSTRAINT IF EXISTS ck_report_job_channel_resolved;

-- 2. Thêm lại ràng buộc mới đồng bộ hoàn hảo với Java Enum (SYNC, ASYNC)
ALTER TABLE report_job ADD CONSTRAINT ck_report_job_channel_requested CHECK (channel_requested IN ('AUTO', 'SYNC', 'ASYNC'));
ALTER TABLE report_job ADD CONSTRAINT ck_report_job_channel_resolved CHECK (channel_resolved IS NULL OR channel_resolved IN ('SYNC', 'ASYNC'));