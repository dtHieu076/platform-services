ALTER TABLE failures
    ADD COLUMN IF NOT EXISTS error_code VARCHAR(255),
    ADD COLUMN IF NOT EXISTS normalized_message TEXT;

CREATE INDEX IF NOT EXISTS idx_failures_error_code ON failures (error_code);

ALTER TABLE llm_call_logs
    ADD COLUMN IF NOT EXISTS environment_id UUID;

CREATE INDEX IF NOT EXISTS idx_lcl_env_occurred
    ON llm_call_logs (environment_id, occurred_at DESC);