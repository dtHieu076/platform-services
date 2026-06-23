-- V13: report_result
CREATE TABLE report_result (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id          UUID         NOT NULL,
    storage_key     VARCHAR(512) NOT NULL,
    output_format   VARCHAR(8)   NOT NULL,
    file_size_bytes BIGINT       NOT NULL,
    checksum        VARCHAR(64),
    status          VARCHAR(16)  NOT NULL,
    ttl_expires_at  TIMESTAMPTZ  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_result_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT uq_report_result_job_id UNIQUE (job_id),
    CONSTRAINT ck_report_result_status CHECK (status IN ('AVAILABLE', 'EXPIRED'))
);

CREATE INDEX idx_report_result_ttl_expires_at ON report_result (ttl_expires_at);
CREATE INDEX idx_report_result_status ON report_result (status);

COMMENT ON TABLE report_result IS 'Káº¿t quáº£ render cá»§a report_job (1-1 vá»›i job, chá»‰ cÃ³ khi SUCCESS)';
COMMENT ON COLUMN report_result.storage_key IS 'Object Storage key';
COMMENT ON COLUMN report_result.ttl_expires_at IS 'DÃ¹ng cho UC-D08 cleanup';

-- ÄÃ³ng tham chiáº¿u vÃ²ng: thÃªm FK report_job.result_id -> report_result.id
ALTER TABLE report_job
    ADD CONSTRAINT fk_report_job_result
        FOREIGN KEY (result_id) REFERENCES report_result (id);