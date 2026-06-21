-- V8: incoming_data
-- LÆ°u Ã½: incoming_data.claimed_by_job_id tham chiáº¿u report_job, nhÆ°ng report_job Ä‘Æ°á»£c táº¡o á»Ÿ V9
-- (report_job khÃ´ng tham chiáº¿u ngÆ°á»£c incoming_data báº±ng FK â€” correlation_id chá»‰ lÃ  cá»™t liÃªn káº¿t logic,
-- khÃ´ng pháº£i FK). VÃ¬ váº­y cá»™t claimed_by_job_id Ä‘Æ°á»£c táº¡o KHÃ”NG kÃ¨m FK táº¡i Ä‘Ã¢y,
-- FK constraint Ä‘Æ°á»£c thÃªm á»Ÿ V9 (sau khi báº£ng report_job Ä‘Ã£ tá»“n táº¡i).
CREATE TABLE incoming_data (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    correlation_id    VARCHAR(128) NOT NULL,
    tenant_id         UUID         NOT NULL,
    report_code       VARCHAR(128) NOT NULL,
    payload           JSONB        NOT NULL,
    claimed_by_job_id UUID,
    received_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at        TIMESTAMPTZ  NOT NULL,

    CONSTRAINT fk_incoming_data_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_incoming_data_tenant_correlation UNIQUE (tenant_id, correlation_id)
);

CREATE INDEX idx_incoming_data_expires_at ON incoming_data (expires_at);

COMMENT ON TABLE incoming_data IS 'Cache táº¡m cho data push (Provider/Consumer push trÆ°á»›c khi job claim)';
COMMENT ON COLUMN incoming_data.correlation_id IS 'Do Provider/Consumer cung cáº¥p khi push';
COMMENT ON COLUMN incoming_data.payload IS 'Dá»¯ liá»‡u push (náº¿u lá»›n, lÆ°u reference tá»›i Object Storage thay vÃ¬ inline)';
COMMENT ON COLUMN incoming_data.claimed_by_job_id IS 'Set khi 1 job Ä‘Ã£ dÃ¹ng data nÃ y (UC-CORE-03); FK Ä‘Æ°á»£c thÃªm á»Ÿ V9';
COMMENT ON COLUMN incoming_data.expires_at IS 'TTL ngáº¯n (vÃ­ dá»¥ 1 giá») náº¿u chÆ°a Ä‘Æ°á»£c job nÃ o claim';