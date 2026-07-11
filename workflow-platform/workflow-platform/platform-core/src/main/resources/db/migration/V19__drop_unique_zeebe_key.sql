-- V19: Loại bỏ ràng buộc unique của zeebe_process_definition_key để hỗ trợ redeploy sơ đồ BPMN trùng lặp
ALTER TABLE process_definition_versions 
    DROP CONSTRAINT IF EXISTS uq_pdv_zeebe_definition_key;

-- Tạo index thay thế để tối ưu hiệu năng truy vấn theo khóa của Zeebe
CREATE INDEX IF NOT EXISTS idx_pdv_zeebe_key 
    ON process_definition_versions (zeebe_process_definition_key);