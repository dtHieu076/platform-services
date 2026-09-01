-- =========================================================================
-- V28: Bổ sung lại các cột lưu cấu hình Kafka Transport cho Services (US-033 / UC-SM-01)
-- =========================================================================

ALTER TABLE services
    ADD COLUMN IF NOT EXISTS kafka_command_topic VARCHAR(255),
    ADD COLUMN IF NOT EXISTS kafka_result_topic VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_services_communication_mode ON services (communication_mode);
