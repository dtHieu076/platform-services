-- =============================================================================
-- V14__report_job_field_usage.sql  (US-044 #2 · PA C · Z)
--   Ghi "field khai báo của definition version có được FEED DATA không" khi render
--   1 job THÀNH CÔNG. resolved=true nếu jsonPath của binding resolve được giá trị từ
--   payload; false nếu binding data-driven nhưng không có data. binding jsonPath NULL
--   (dùng default JRXML) KHÔNG được ghi. Nguồn cho US-044 S2 (impact theo field).
--   Chạy sau V13.
-- =============================================================================
CREATE TABLE report_job_field_usage (
    id            UUID          PRIMARY KEY,
    job_id        UUID          NOT NULL,
    definition_id UUID          NOT NULL,
    version_id    UUID          NOT NULL,
    field_name    VARCHAR(128)  NOT NULL,
    resolved      BOOLEAN       NOT NULL,
    recorded_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_field_usage_job FOREIGN KEY (job_id)
        REFERENCES report_job (id) ON DELETE CASCADE
);
CREATE INDEX idx_field_usage_version_field ON report_job_field_usage (version_id, field_name);
CREATE INDEX idx_field_usage_definition    ON report_job_field_usage (definition_id);
CREATE INDEX idx_field_usage_recorded      ON report_job_field_usage (recorded_at);
