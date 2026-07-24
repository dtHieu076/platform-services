-- jobs: shadow record for Zeebe Jobs (UC-24, UC-32). topic_id and
-- locked_by_service_id reference tables created later (V7, V8); omitted as
-- foreign keys for the same forward-reference reason documented in V2.
CREATE TABLE jobs (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    zeebe_job_key             BIGINT        NOT NULL,
    process_instance_id       UUID          REFERENCES process_instances(id),
    element_instance_key      BIGINT,
    topic_id                  UUID,
    activity_id               VARCHAR(255)  NOT NULL,
    activity_name             VARCHAR(255),
    status                    VARCHAR(50)   NOT NULL,
    locked_by_service_id      UUID,
    lock_expiry_time          TIMESTAMPTZ,
    worker_instance_id        VARCHAR(255),
    retry_count                INTEGER       NOT NULL DEFAULT 0,
    retry_remaining           INTEGER,
    error_message              TEXT,
    error_details              TEXT,
    error_code                VARCHAR(100),
    completed_at               TIMESTAMPTZ,
    processing_duration_ms     INTEGER,
    created_at                 TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_jobs_zeebe_job_key UNIQUE (zeebe_job_key)
);

CREATE INDEX idx_jobs_topic_status ON jobs (topic_id, status);
CREATE INDEX idx_jobs_process_instance ON jobs (process_instance_id);
CREATE INDEX idx_jobs_locked_by_service_status ON jobs (locked_by_service_id, status);

-- incidents: shadow record for Zeebe Incidents (UC-25..UC-29). topic_id
-- references topics, created later in V7; omitted as a foreign key for the
-- same forward-reference reason documented in V2.
CREATE TABLE incidents (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    zeebe_incident_key       BIGINT        NOT NULL,
    process_instance_id      UUID          REFERENCES process_instances(id),
    job_id                   UUID          REFERENCES jobs(id),
    topic_id                 UUID,
    element_instance_key     BIGINT,
    incident_type            VARCHAR(100)  NOT NULL,
    incident_message         TEXT,
    status                   VARCHAR(50)   NOT NULL,
    retry_attempts           INTEGER       NOT NULL DEFAULT 0,
    last_retry_at            TIMESTAMPTZ,
    resolved_at              TIMESTAMPTZ,
    resolved_by              UUID,
    resolution_note          TEXT,
    created_at               TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_incidents_zeebe_incident_key UNIQUE (zeebe_incident_key)
);

CREATE INDEX idx_incidents_instance_status ON incidents (process_instance_id, status);
CREATE INDEX idx_incidents_topic_status ON incidents (topic_id, status);
CREATE INDEX idx_incidents_status_created ON incidents (status, created_at);

-- incident_comments: free-form operator notes attached to an incident.
CREATE TABLE incident_comments (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id    UUID          NOT NULL REFERENCES incidents(id),
    comment        TEXT          NOT NULL,
    commented_by   UUID          NOT NULL,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_incident_comments_incident ON incident_comments (incident_id);
