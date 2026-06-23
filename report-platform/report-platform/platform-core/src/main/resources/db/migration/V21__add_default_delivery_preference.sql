-- V21: Bổ sung cột lưu trữ Cấu hình Phân phối Mặc định (delivery_preference) dạng JSONB vào phiên bản định nghĩa báo cáo
ALTER TABLE report_definition_version 
ADD COLUMN IF NOT EXISTS delivery_preference JSONB;

COMMENT ON COLUMN report_definition_version.delivery_preference IS 'Cấu hình phân phối mặc định: {"webhookUrl": "...", "useKafkaTopic": true, "allowPolling": true}';