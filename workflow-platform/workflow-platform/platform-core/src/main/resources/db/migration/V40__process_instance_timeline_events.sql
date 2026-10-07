-- V40: Bảng timeline append-only cho process instance.
-- Ghi mọi bước: instance lifecycle, element, job, variable, incident, usertask.
-- Nguồn ghi: CORE handlers (SDK-facing) + ZEEBE_EXPORT handlers.

CREATE TABLE process_instance_timeline_events (
    id                     UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id    UUID         NOT NULL REFERENCES process_instances(id) ON DELETE CASCADE,
    environment_id         UUID         NOT NULL REFERENCES environments(id),
    occurred_at            TIMESTAMPTZ  NOT NULL,
    zeebe_position         BIGINT,
    event_type             VARCHAR(64)  NOT NULL,
    source                 VARCHAR(16)  NOT NULL,

    actor_type             VARCHAR(16),
    actor_id               UUID,

    worker_instance_id     VARCHAR(255),
    worker_service_id      UUID,
    worker_service_name    VARCHAR(255),

    element_id             VARCHAR(255),
    element_name           VARCHAR(255),
    element_instance_key   BIGINT,
    job_key                BIGINT,
    topic_name             VARCHAR(255),

    variables_received     JSONB,
    variables_emitted      JSONB,

    error_code             VARCHAR(255),
    error_message          TEXT,
    duration_ms            INTEGER,

    correlation_id         VARCHAR(255),
    request_id             VARCHAR(255),
    metadata               JSONB,

    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_pitl_instance_occurred
    ON process_instance_timeline_events (process_instance_id, occurred_at, created_at);

CREATE INDEX idx_pitl_type_occurred
    ON process_instance_timeline_events (event_type, occurred_at);

CREATE INDEX idx_pitl_worker
    ON process_instance_timeline_events (worker_instance_id);

-- Idempotent cho ZEEBE_EXPORT replay: (instance, position) unique khi position IS NOT NULL.
CREATE UNIQUE INDEX uq_pitl_instance_position
    ON process_instance_timeline_events (process_instance_id, zeebe_position)
    WHERE zeebe_position IS NOT NULL;