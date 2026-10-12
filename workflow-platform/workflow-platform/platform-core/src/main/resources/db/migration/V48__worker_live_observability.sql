ALTER TABLE jobs
    ADD COLUMN IF NOT EXISTS locked_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_jobs_pending_topic_created
    ON jobs (environment_id, topic_name, created_at)
    WHERE status = 'pending';

CREATE INDEX IF NOT EXISTS idx_jobs_worker_status_locked
    ON jobs (
        environment_id,
        locked_by_service_id,
        worker_instance_id,
        status,
        locked_at
    )
    WHERE worker_instance_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_jobs_worker_completed
    ON jobs (
        environment_id,
        locked_by_service_id,
        worker_instance_id,
        completed_at
    )
    WHERE worker_instance_id IS NOT NULL
      AND completed_at IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_incidents_job_status_created
    ON incidents (job_id, status, created_at)
    WHERE job_id IS NOT NULL;