-- topics: platform-level registry of Zeebe Job Types (UC-30, UC-31, UC-35).
-- topics.name maps 1:1 to zeebe:taskDefinition type in the BPMN.
CREATE TABLE topics (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id  UUID          NOT NULL REFERENCES environments(id),
    name            VARCHAR(255)  NOT NULL,
    description     TEXT,
    owner_team_id   UUID          REFERENCES teams(id),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_topics_env_name UNIQUE (environment_id, name)
);

CREATE INDEX idx_topics_owner_team ON topics (owner_team_id);

-- topic_configs: retry and lock-timeout policy per job type (UC-30, UC-31).
CREATE TABLE topic_configs (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id                    UUID           NOT NULL REFERENCES topics(id),
    lock_timeout_ms             INTEGER        NOT NULL DEFAULT 300000,
    retry_max_count             INTEGER        NOT NULL DEFAULT 3,
    retry_backoff_strategy      VARCHAR(50)    NOT NULL DEFAULT 'fixed',
    retry_initial_interval_ms   INTEGER        NOT NULL DEFAULT 5000,
    retry_backoff_multiplier    DECIMAL(4,2)   DEFAULT 2.0,
    retry_max_interval_ms       INTEGER,
    updated_by                  UUID,
    updated_at                  TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT uq_topic_configs_topic UNIQUE (topic_id)
);

-- Now that jobs, incidents and topics all exist, wire the forward references
-- that were intentionally left as plain columns in V6.
ALTER TABLE jobs
    ADD CONSTRAINT fk_jobs_topic FOREIGN KEY (topic_id) REFERENCES topics(id);

ALTER TABLE incidents
    ADD CONSTRAINT fk_incidents_topic FOREIGN KEY (topic_id) REFERENCES topics(id);
