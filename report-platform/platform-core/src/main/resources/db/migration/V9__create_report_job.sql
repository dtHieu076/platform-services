-- V9: report_job (báº£ng trung tÃ¢m â€” Ä‘áº¡i diá»‡n cho ReportRequest/Job)
CREATE TABLE report_job (
    id                           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                    UUID         NOT NULL,
    report_definition_version_id UUID         NOT NULL,
    correlation_id               VARCHAR(128),
    channel_requested            VARCHAR(8)   NOT NULL,
    channel_resolved             VARCHAR(8),
    auto_decision_reason         VARCHAR(64),
    params                       JSONB        NOT NULL,
    delivery_preference          JSONB,
    status                       VARCHAR(20)  NOT NULL,
    failure_reason               TEXT,
    result_id                    UUID,
    created_at                   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    started_at                   TIMESTAMPTZ,
    completed_at                 TIMESTAMPTZ,
    updated_at                   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_job_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_report_job_rdv
        FOREIGN KEY (report_definition_version_id) REFERENCES report_definition_version (id),
    CONSTRAINT ck_report_job_channel_requested CHECK (channel_requested IN ('AUTO', 'HTTP', 'KAFKA')),
    CONSTRAINT ck_report_job_channel_resolved CHECK (channel_resolved IS NULL OR channel_resolved IN ('HTTP', 'KAFKA')),
    CONSTRAINT ck_report_job_status CHECK (status IN (
        'PENDING', 'RESOLVING_DATA', 'PROCESSING', 'RENDERING',
        'AWAITING_RETRY', 'DEAD_LETTER', 'SUCCESS', 'FAILED', 'CANCELLED', 'CANCEL_REQUESTED'
    ))
);

CREATE INDEX idx_report_job_tenant_id_status ON report_job (tenant_id, status);
CREATE INDEX idx_report_job_correlation_id ON report_job (correlation_id);
CREATE INDEX idx_report_job_created_at ON report_job (created_at);
CREATE INDEX idx_report_job_rdv_id ON report_job (report_definition_version_id);

COMMENT ON TABLE report_job IS 'Báº£ng trung tÃ¢m â€” Ä‘áº¡i diá»‡n cho ReportRequest/Job. id chÃ­nh lÃ  reportRequestId';
COMMENT ON COLUMN report_job.report_definition_version_id IS 'Snapshot version táº¡i thá»i Ä‘iá»ƒm táº¡o job';
COMMENT ON COLUMN report_job.correlation_id IS 'LiÃªn káº¿t tá»›i incoming_data náº¿u cÃ³ push trÆ°á»›c';
COMMENT ON COLUMN report_job.channel_requested IS 'GiÃ¡ trá»‹ Consumer truyá»n vÃ o';
COMMENT ON COLUMN report_job.channel_resolved IS 'GiÃ¡ trá»‹ thá»±c táº¿ sau khi UC-CORE-02 quyáº¿t Ä‘á»‹nh';
COMMENT ON COLUMN report_job.auto_decision_reason IS 'TÃ­n hiá»‡u nÃ o match (audit, vÃ­ dá»¥ RECORD_COUNT_EXCEEDED)';
COMMENT ON COLUMN report_job.params IS 'Tham sá»‘ request gá»‘c';
COMMENT ON COLUMN report_job.delivery_preference IS '{"webhookUrl": "...", "useKafkaTopic": true, "allowPolling": true}';
COMMENT ON COLUMN report_job.failure_reason IS 'LÃ½ do khi FAILED';
COMMENT ON COLUMN report_job.started_at IS 'Khi chuyá»ƒn khá»i PENDING';
COMMENT ON COLUMN report_job.completed_at IS 'Khi vÃ o tráº¡ng thÃ¡i terminal';

-- ÄÃ³ng tham chiáº¿u vÃ²ng: thÃªm FK incoming_data.claimed_by_job_id -> report_job.id
ALTER TABLE incoming_data
    ADD CONSTRAINT fk_incoming_data_claimed_by_job
        FOREIGN KEY (claimed_by_job_id) REFERENCES report_job (id);

-- V_xx__add_resolved_data_payload_to_report_job.sql
ALTER TABLE report_job
    ADD COLUMN resolved_data_payload JSONB;