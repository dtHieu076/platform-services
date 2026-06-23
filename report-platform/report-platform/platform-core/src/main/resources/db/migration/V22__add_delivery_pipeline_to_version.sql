-- V21: Bổ sung cấu hình mảng chuỗi xử lý hậu kỳ (delivery_pipeline) vào phiên bản định nghĩa báo cáo
ALTER TABLE report_definition_version 
ADD COLUMN IF NOT EXISTS delivery_pipeline JSONB;

COMMENT ON COLUMN report_definition_version.delivery_pipeline IS 'Mảng các bước xử lý hậu kỳ dạng JSONB: [{"processor": "S3_UPLOAD", "config": {...}}, ...]';