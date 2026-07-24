-- background_jobs: generic asynchronous job queue shared by bulk retry
-- (UC-28), instance migration (UC-10), config restore (UC-46), and report
-- export (UC-58).
CREATE TABLE background_jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_type        VARCHAR(50)   NOT NULL,
    status          VARCHAR(50)   NOT NULL DEFAULT 'queued',
    payload         JSONB         NOT NULL,
    result          JSONB,
    error_message   TEXT,
    created_by      UUID          REFERENCES users(id),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ
);

CREATE INDEX idx_background_jobs_type_status ON background_jobs (job_type, status);
CREATE INDEX idx_background_jobs_created_by_created ON background_jobs (created_by, created_at);
