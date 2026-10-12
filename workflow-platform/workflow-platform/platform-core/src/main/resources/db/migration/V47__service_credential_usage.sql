-- Track last used time + daily use count for each service credential.
ALTER TABLE service_credentials
    ADD COLUMN IF NOT EXISTS last_used_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_used_ip VARCHAR(64);

CREATE TABLE IF NOT EXISTS credential_usage_stats (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    credential_id   UUID          NOT NULL REFERENCES service_credentials(id) ON DELETE CASCADE,
    usage_date      DATE          NOT NULL,
    use_count       BIGINT        NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_credential_usage_stats UNIQUE (credential_id, usage_date)
);

CREATE INDEX idx_credential_usage_stats_cred_date
    ON credential_usage_stats (credential_id, usage_date DESC);