-- V12: dead_letter_record
CREATE TABLE dead_letter_record (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id               UUID         NOT NULL,
    failed_step          VARCHAR(16)  NOT NULL,
    attempt_count        SMALLINT     NOT NULL,
    status               VARCHAR(16)  NOT NULL,
    discard_reason       TEXT,
    resolved_by_admin_id UUID,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at          TIMESTAMPTZ,

    CONSTRAINT fk_dlr_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT uq_dlr_job_id UNIQUE (job_id),
    CONSTRAINT ck_dlr_failed_step CHECK (failed_step IN ('PULL', 'PUSH', 'WEBHOOK', 'STORAGE_UPLOAD')),
    CONSTRAINT ck_dlr_status CHECK (status IN ('PENDING_REVIEW', 'RETRIED', 'DISCARDED'))
);

COMMENT ON TABLE dead_letter_record IS 'Má»™t job chá»‰ cÃ³ tá»‘i Ä‘a 1 DLQ record Ä‘ang má»Ÿ (UNIQUE job_id)';
COMMENT ON COLUMN dead_letter_record.discard_reason IS 'Nháº­p bá»Ÿi Admin khi discard';
COMMENT ON COLUMN dead_letter_record.resolved_by_admin_id IS 'FK -> admin_user.id; FK chÃ­nh thá»©c Ä‘Æ°á»£c thÃªm á»Ÿ V15';

-- Ghi chÃº spec: náº¿u muá»‘n cho phÃ©p lá»‹ch sá»­ nhiá»u record/job theo thá»i gian, thay UNIQUE(job_id) á»Ÿ trÃªn
-- báº±ng partial unique index: UNIQUE(job_id) WHERE status = 'PENDING_REVIEW'.