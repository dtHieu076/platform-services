CREATE TABLE failure_context_snapshots (
    id              UUID PRIMARY KEY,
    failure_id      UUID NOT NULL,
    environment_id  UUID NOT NULL,
    prompt_hash     VARCHAR(64),
    context_json    JSONB NOT NULL,
    captured_at     TIMESTAMPTZ NOT NULL,
    llm_called_at   TIMESTAMPTZ,
    llm_call_log_id UUID,
    CONSTRAINT fk_fcs_failure FOREIGN KEY (failure_id) REFERENCES failures(id) ON DELETE CASCADE
);

CREATE INDEX idx_fcs_failure_id ON failure_context_snapshots(failure_id);