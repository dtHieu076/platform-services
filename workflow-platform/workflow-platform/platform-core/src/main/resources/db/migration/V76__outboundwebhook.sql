-- V76: Nâng cấp hệ thống notification → outbound webhook production-grade.
-- Thay thế webhook_subscriptions/webhook_delivery_logs bằng kiến trúc
-- event-sourced: outbound_webhook_events + delivery_attempts.

-- ────────────────────────────────────────────────────────────
-- 1. Rename bảng cũ
-- ────────────────────────────────────────────────────────────
ALTER TABLE webhook_subscriptions RENAME TO outbound_webhook_endpoints;
ALTER TABLE webhook_delivery_logs RENAME TO outbound_webhook_delivery_attempts;

-- ────────────────────────────────────────────────────────────
-- 2. Endpoint — thêm cột mới
-- ────────────────────────────────────────────────────────────
ALTER TABLE outbound_webhook_endpoints
    ADD COLUMN IF NOT EXISTS secret_prefix VARCHAR(32),
    ADD COLUMN IF NOT EXISTS rate_limit_per_second INT NOT NULL DEFAULT 10,
    ADD COLUMN IF NOT EXISTS ip_allowlist JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS consecutive_failures INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_success_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_failure_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_failure_reason TEXT,
    ADD COLUMN IF NOT EXISTS owner_team_id UUID,
    ADD COLUMN IF NOT EXISTS paused_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;

-- Backfill status từ cột active
UPDATE outbound_webhook_endpoints
SET status = CASE WHEN active THEN 'ACTIVE' ELSE 'PAUSED' END;

-- Backfill owner_team_id = scope_team_id
UPDATE outbound_webhook_endpoints
SET owner_team_id = scope_team_id
WHERE owner_team_id IS NULL;

-- Backfill secret_prefix từ secret_encrypted
UPDATE outbound_webhook_endpoints
SET secret_prefix = LEFT(secret_encrypted, 12)
WHERE secret_prefix IS NULL;

-- event_types: ưu tiên event_types_json (canonical cho entity cũ), nếu có
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'outbound_webhook_endpoints'
          AND column_name = 'event_types_json'
    ) THEN
        UPDATE outbound_webhook_endpoints
        SET event_types = event_types_json::jsonb
        WHERE event_types_json IS NOT NULL;

        ALTER TABLE outbound_webhook_endpoints DROP COLUMN event_types_json;
    END IF;
END $$;

-- Drop cột cũ không còn dùng
ALTER TABLE outbound_webhook_endpoints DROP COLUMN IF EXISTS active;

ALTER TABLE outbound_webhook_endpoints
    ALTER COLUMN owner_team_id SET NOT NULL,
    ALTER COLUMN secret_prefix SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_owhe_env_status
    ON outbound_webhook_endpoints (environment_id, status)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_owhe_env_owner
    ON outbound_webhook_endpoints (environment_id, owner_team_id)
    WHERE deleted_at IS NULL;

-- ────────────────────────────────────────────────────────────
-- 3. Delivery attempts — align schema
-- ────────────────────────────────────────────────────────────
ALTER TABLE outbound_webhook_delivery_attempts
    RENAME COLUMN webhook_subscription_id TO endpoint_id;

ALTER TABLE outbound_webhook_delivery_attempts
    ADD COLUMN IF NOT EXISTS event_id UUID,
    ADD COLUMN IF NOT EXISTS target_url TEXT,
    ADD COLUMN IF NOT EXISTS http_status INT,
    ADD COLUMN IF NOT EXISTS latency_ms BIGINT,
    ADD COLUMN IF NOT EXISTS failure_class VARCHAR(20),
    ADD COLUMN IF NOT EXISTS signature_valid BOOLEAN,
    ADD COLUMN IF NOT EXISTS occurred_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS response_body_preview TEXT;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'outbound_webhook_delivery_attempts'
          AND column_name = 'created_at'
    ) THEN
        UPDATE outbound_webhook_delivery_attempts
        SET occurred_at = COALESCE(delivered_at, created_at, now())
        WHERE occurred_at IS NULL;
    ELSE
        -- Fallback nếu không có cột created_at
        UPDATE outbound_webhook_delivery_attempts
        SET occurred_at = COALESCE(delivered_at, now())
        WHERE occurred_at IS NULL;
    END IF;
END $$;

UPDATE outbound_webhook_delivery_attempts
SET http_status = http_status
WHERE http_status IS NULL;

-- Backfill attempt_number (đã tồn tại) + drop các cột legacy
ALTER TABLE outbound_webhook_delivery_attempts
    DROP COLUMN IF EXISTS success,
    DROP COLUMN IF EXISTS payload,
    DROP COLUMN IF EXISTS payload_json,
    DROP COLUMN IF EXISTS attempt_count,
    DROP COLUMN IF EXISTS delivered_at;

ALTER TABLE outbound_webhook_delivery_attempts
    ALTER COLUMN occurred_at SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_owda_endpoint_occurred
    ON outbound_webhook_delivery_attempts (endpoint_id, occurred_at DESC);

-- ────────────────────────────────────────────────────────────
-- 4. Event table
-- ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS outbound_webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    endpoint_id UUID NOT NULL REFERENCES outbound_webhook_endpoints(id) ON DELETE CASCADE,
    event_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    schema_version VARCHAR(20) NOT NULL DEFAULT '1.0',
    aggregate_id UUID,
    correlation_key VARCHAR(255),
    payload_json JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    deadline TIMESTAMPTZ NOT NULL,
    last_failure_class VARCHAR(20),
    last_failure_reason TEXT,
    last_http_status INT,
    last_latency_ms BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    delivered_at TIMESTAMPTZ,
    CONSTRAINT uq_owe_endpoint_event UNIQUE (endpoint_id, event_id),
    CONSTRAINT chk_owe_status CHECK (status IN ('PENDING', 'DELIVERED', 'DEAD_LETTER'))
);

CREATE INDEX IF NOT EXISTS idx_owe_due
    ON outbound_webhook_events (status, next_attempt_at)
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_owe_endpoint_status
    ON outbound_webhook_events (endpoint_id, status, occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_owe_correlation
    ON outbound_webhook_events (endpoint_id, correlation_key, occurred_at)
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_owe_dead_letter
    ON outbound_webhook_events (endpoint_id, occurred_at DESC)
    WHERE status = 'DEAD_LETTER';

-- FK attempts → events
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_owa_event'
    ) THEN
        ALTER TABLE outbound_webhook_delivery_attempts
            ADD CONSTRAINT fk_owa_event FOREIGN KEY (event_id)
            REFERENCES outbound_webhook_events(id) ON DELETE CASCADE;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_owa_event
    ON outbound_webhook_delivery_attempts (event_id, attempt_number);

COMMENT ON TABLE outbound_webhook_events IS
    'Durable event queue — 1 row/(event × endpoint). Dispatch bất đồng bộ.';

COMMENT ON TABLE outbound_webhook_endpoints IS
    'Cấu hình endpoint nhận webhook. Chứa secret đã mã hoá AES-GCM.';