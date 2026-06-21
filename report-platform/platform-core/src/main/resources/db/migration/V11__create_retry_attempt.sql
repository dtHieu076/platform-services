-- V11: retry_attempt
CREATE TABLE retry_attempt (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id          UUID         NOT NULL,
    attempt_type    VARCHAR(16)  NOT NULL,
    attempt_number  SMALLINT     NOT NULL,
    error_code      VARCHAR(32),
    error_message   TEXT,
    attempted_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    next_retry_at   TIMESTAMPTZ,

    CONSTRAINT fk_retry_attempt_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT ck_retry_attempt_type CHECK (attempt_type IN ('PULL', 'PUSH', 'WEBHOOK', 'STORAGE_UPLOAD'))
);

CREATE INDEX idx_retry_attempt_job_id_type ON retry_attempt (job_id, attempt_type);

COMMENT ON TABLE retry_attempt IS 'Lá»‹ch sá»­ cÃ¡c láº§n retry pull/push/webhook/upload cá»§a 1 report_job';
COMMENT ON COLUMN retry_attempt.attempt_number IS 'Báº¯t Ä‘áº§u tá»« 1';
COMMENT ON COLUMN retry_attempt.error_code IS 'VÃ­ dá»¥ TIMEOUT, 5XX, CONNECTION_REFUSED';
COMMENT ON COLUMN retry_attempt.next_retry_at IS 'Lá»‹ch retry káº¿ tiáº¿p (náº¿u cÃ²n)';