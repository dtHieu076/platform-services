-- V15__service_health_check_history.sql
-- Tạo bảng lưu vết lịch sử kiểm tra sức khỏe (Health Check History) của các dịch vụ vệ tinh (US-030).
CREATE TABLE service_health_checks (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id    UUID         NOT NULL REFERENCES services(id),
    checked_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    method        VARCHAR(50)  NOT NULL, -- rest_heartbeat | kafka_probe
    success       BOOLEAN      NOT NULL,
    latency_ms    INTEGER      NOT NULL,
    error_detail  TEXT
);

-- Index tối ưu hóa tốc độ truy vấn lịch sử health check mới nhất của từng service.
CREATE INDEX idx_shc_service_time ON service_health_checks (service_id, checked_at DESC);