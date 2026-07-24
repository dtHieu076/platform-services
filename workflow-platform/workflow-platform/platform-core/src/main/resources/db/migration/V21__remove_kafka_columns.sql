-- V21__remove_kafka_columns.sql
-- Loại bỏ các cột lưu cấu hình Kafka của các dịch vụ vệ tinh do đã gỡ bỏ hạ tầng Kafka
ALTER TABLE services DROP COLUMN IF EXISTS kafka_command_topic;
ALTER TABLE services DROP COLUMN IF EXISTS kafka_result_topic;
