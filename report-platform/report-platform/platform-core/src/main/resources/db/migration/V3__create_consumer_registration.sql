-- V3: consumer_registration
CREATE TABLE consumer_registration (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                  UUID         NOT NULL,
    api_key_hash               VARCHAR(255) NOT NULL,
    api_key_prefix             VARCHAR(12)  NOT NULL,
    request_rate_limit_per_min INT          NOT NULL DEFAULT 120,
    max_concurrent_jobs        INT          NOT NULL DEFAULT 20,
    max_jobs_per_day           INT          NOT NULL DEFAULT 5000,
    status                     VARCHAR(16)  NOT NULL,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_consumer_registration_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_consumer_registration_api_key_hash UNIQUE (api_key_hash),
    CONSTRAINT ck_consumer_registration_status CHECK (status IN ('ACTIVE', 'REVOKED'))
);

CREATE INDEX idx_consumer_registration_tenant_id ON consumer_registration (tenant_id);

COMMENT ON TABLE consumer_registration IS 'ÄÄƒng kÃ½ vai trÃ² Consumer cá»§a 1 tenant (gá»i report)';