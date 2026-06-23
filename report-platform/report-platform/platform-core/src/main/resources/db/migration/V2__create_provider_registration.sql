-- V2: provider_registration
CREATE TABLE provider_registration (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id               UUID          NOT NULL,
    callback_url            VARCHAR(512)  NOT NULL,
    api_key_hash            VARCHAR(255)  NOT NULL,
    api_key_prefix          VARCHAR(12)   NOT NULL,
    max_attempts            SMALLINT,
    initial_backoff_ms      INT,
    backoff_multiplier      NUMERIC(3,1),
    timeout_ms              INT,
    pull_rate_limit_per_min INT           NOT NULL DEFAULT 60,
    max_payload_bytes       BIGINT        NOT NULL DEFAULT 5242880,
    status                  VARCHAR(16)   NOT NULL,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT fk_provider_registration_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_provider_registration_api_key_hash UNIQUE (api_key_hash),
    CONSTRAINT ck_provider_registration_status CHECK (status IN ('ACTIVE', 'REVOKED'))
);

CREATE INDEX idx_provider_registration_tenant_id ON provider_registration (tenant_id);

COMMENT ON TABLE provider_registration IS 'ÄÄƒng kÃ½ vai trÃ² Provider cá»§a 1 tenant (expose Pull Callback, push data)';
COMMENT ON COLUMN provider_registration.callback_url IS 'Endpoint Pull Callback do Provider SDK expose';
COMMENT ON COLUMN provider_registration.max_attempts IS 'Override; NULL = dÃ¹ng default toÃ n cá»¥c (3)';
COMMENT ON COLUMN provider_registration.initial_backoff_ms IS 'Override; NULL = default (2000)';
COMMENT ON COLUMN provider_registration.backoff_multiplier IS 'Override; NULL = default (2.0)';
COMMENT ON COLUMN provider_registration.timeout_ms IS 'Override; NULL = default (30000)';
COMMENT ON COLUMN provider_registration.pull_rate_limit_per_min IS 'Quota theo UC-CORE-09';
COMMENT ON COLUMN provider_registration.max_payload_bytes IS 'Máº·c Ä‘á»‹nh 5MB';