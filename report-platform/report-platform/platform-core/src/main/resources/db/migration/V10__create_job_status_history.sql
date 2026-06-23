-- V10: job_status_history
CREATE TABLE job_status_history (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id      UUID         NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20)  NOT NULL,
    reason      TEXT,
    actor_type  VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_jsh_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT ck_jsh_actor_type CHECK (actor_type IN ('SYSTEM', 'CONSUMER', 'ADMIN'))
);

CREATE INDEX idx_jsh_job_id_created_at ON job_status_history (job_id, created_at);

COMMENT ON TABLE job_status_history IS 'Lá»‹ch sá»­ chuyá»ƒn tráº¡ng thÃ¡i cá»§a report_job';
COMMENT ON COLUMN job_status_history.from_status IS 'NULL náº¿u lÃ  báº£n ghi táº¡o job Ä‘áº§u tiÃªn';
COMMENT ON COLUMN job_status_history.actor_type IS 'Ai/cÃ¡i gÃ¬ gÃ¢y ra transition';