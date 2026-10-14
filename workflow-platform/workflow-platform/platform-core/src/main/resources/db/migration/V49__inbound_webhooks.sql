-- Inbound webhook feature: 2 bảng phục vụ cấu hình endpoint + nhật ký event.
-- Tham chiếu: ThietKeInboundWebhook.md

-- ============================================================
-- Bảng webhook_endpoints: cấu hình điểm nhận webhook
-- ============================================================
CREATE TABLE webhook_endpoints (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id              UUID          NOT NULL REFERENCES environments(id),
    name                        VARCHAR(255)  NOT NULL,
    description                 TEXT,
    provider                    VARCHAR(50)   NOT NULL,
    path_secret                 VARCHAR(64)   NOT NULL,
    checksum_key_encrypted      TEXT          NOT NULL,
    checksum_key_prefix         VARCHAR(16)   NOT NULL,
    signature_header            VARCHAR(100)  NOT NULL,
    signature_algorithm         VARCHAR(50)   NOT NULL,
    action_type                 VARCHAR(50)   NOT NULL,
    target_process_key          VARCHAR(255),
    target_message_name         VARCHAR(255),
    target_signal_name          VARCHAR(255),
    payload_mapping_json        JSONB,
    ip_allowlist_json           JSONB,
    rate_limit_per_min          INTEGER       NOT NULL DEFAULT 100,
    enabled                     BOOLEAN       NOT NULL DEFAULT true,
    owner_team_id               UUID          REFERENCES teams(id),
    created_by                  UUID          REFERENCES users(id),
    created_at                  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    disabled_at                 TIMESTAMPTZ,
    deleted_at                  TIMESTAMPTZ,

    CONSTRAINT uq_whep_path_secret UNIQUE (path_secret),
    CONSTRAINT chk_whep_action_target CHECK (
        (action_type = 'start_process'    AND target_process_key  IS NOT NULL) OR
        (action_type = 'correlate_message' AND target_message_name IS NOT NULL) OR
        (action_type = 'broadcast_signal'  AND target_signal_name  IS NOT NULL)
    ),
    CONSTRAINT chk_whep_rate_limit CHECK (rate_limit_per_min BETWEEN 1 AND 100000)
);

CREATE INDEX idx_whep_env_status
    ON webhook_endpoints (environment_id, enabled)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_whep_env_owner_team
    ON webhook_endpoints (environment_id, owner_team_id)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_whep_path_secret
    ON webhook_endpoints (path_secret)
    WHERE deleted_at IS NULL;


-- ============================================================
-- Bảng webhook_events: nhật ký mọi request đến
-- ============================================================
CREATE TABLE webhook_events (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    endpoint_id                 UUID          NOT NULL REFERENCES webhook_endpoints(id),
    environment_id              UUID          NOT NULL REFERENCES environments(id),
    received_at                 TIMESTAMPTZ   NOT NULL DEFAULT now(),
    http_method                 VARCHAR(10)   NOT NULL,
    source_ip                   VARCHAR(45),
    user_agent                  TEXT,
    headers_json                JSONB,
    raw_body                    TEXT,
    body_size_bytes             INTEGER,
    signature_valid             BOOLEAN,
    signature_value             VARCHAR(512),
    status                      VARCHAR(32)   NOT NULL,
    http_response_code          INTEGER,
    error_message               TEXT,
    mapped_variables            JSONB,
    triggered_instance_id       UUID          REFERENCES process_instances(id),
    triggered_at                TIMESTAMPTZ,
    processing_duration_ms      INTEGER,
    dedup_key                   VARCHAR(255)
);

CREATE INDEX idx_we_endpoint_received
    ON webhook_events (endpoint_id, received_at DESC);

CREATE INDEX idx_we_env_received
    ON webhook_events (environment_id, received_at DESC);

CREATE INDEX idx_we_instance
    ON webhook_events (triggered_instance_id);

CREATE INDEX idx_we_status_received
    ON webhook_events (endpoint_id, status, received_at DESC);

-- Chống race condition: 2 request song song cùng dedup_key sẽ fail unique.
-- Partial unique index: chỉ áp dụng khi dedup_key IS NOT NULL.
CREATE UNIQUE INDEX uq_we_endpoint_dedup
    ON webhook_events (endpoint_id, dedup_key)
    WHERE dedup_key IS NOT NULL;