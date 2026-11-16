ALTER TABLE outbound_webhook_endpoints ADD COLUMN IF NOT EXISTS previous_secret_encrypted TEXT;
ALTER TABLE outbound_webhook_endpoints ADD COLUMN IF NOT EXISTS previous_secret_expires_at TIMESTAMPTZ;
ALTER TABLE outbound_webhook_endpoints ADD COLUMN IF NOT EXISTS timeout_ms INTEGER NOT NULL DEFAULT 15000;
ALTER TABLE outbound_webhook_endpoints DROP COLUMN IF EXISTS ip_allowlist;
ALTER TABLE outbound_webhook_delivery_attempts DROP COLUMN IF EXISTS signature_valid;
CREATE TABLE outbound_webhook_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    endpoint_id UUID NOT NULL REFERENCES outbound_webhook_endpoints(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    event_types JSONB NOT NULL,
    filter_json JSONB NOT NULL DEFAULT '{"logic":"AND","conditions":[]}'::jsonb,
    trigger_json JSONB NOT NULL DEFAULT '{"mode":"IMMEDIATE","groupByFields":[]}'::jsonb,
    delivery_policy_json JSONB NOT NULL DEFAULT '{"maxAttempts":6,"maxEventAgeSeconds":86400,"initialDelaySeconds":30,"maxDelaySeconds":21600,"backoffMultiplier":2.0,"retryableStatusCodes":[408,425,429,500,502,503,504]}'::jsonb,
    owner_team_id UUID NOT NULL REFERENCES teams(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    priority INTEGER NOT NULL DEFAULT 0,
    start_at TIMESTAMPTZ,
    end_at TIMESTAMPTZ,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,
    CONSTRAINT chk_owhs_status CHECK (status IN ('ACTIVE','PAUSED','DELETED')),
    CONSTRAINT chk_owhs_time CHECK (end_at IS NULL OR start_at IS NULL OR end_at > start_at)
);
CREATE INDEX idx_owhs_env_status ON outbound_webhook_subscriptions(environment_id,status) WHERE deleted_at IS NULL;
CREATE INDEX idx_owhs_endpoint ON outbound_webhook_subscriptions(endpoint_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_owhs_event_types ON outbound_webhook_subscriptions USING GIN(event_types);
INSERT INTO outbound_webhook_subscriptions (
    id,
    environment_id,
    endpoint_id,
    name,
    description,
    event_types,
    filter_json,
    trigger_json,
    delivery_policy_json,
    owner_team_id,
    status,
    priority,
    created_by,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    environment_id,
    id,
    name || ' subscription',
    description,
    event_types,
    jsonb_build_object(
        'logic', 'AND',
        'conditions',
        jsonb_path_query_array(
            jsonb_build_array(
                CASE
                    WHEN scope_process_definition_id IS NULL THEN NULL
                    ELSE jsonb_build_object(
                        'field', 'processDefinitionId',
                        'operator', 'EQ',
                        'value', scope_process_definition_id::text
                    )
                END,
                CASE
                    WHEN scope_team_id IS NULL THEN NULL
                    ELSE jsonb_build_object(
                        'field', 'teamId',
                        'operator', 'EQ',
                        'value', scope_team_id::text
                    )
                END
            ),
            '$[*] ? (@ != null)'
        )
    ),
    '{"mode":"IMMEDIATE","groupByFields":[]}'::jsonb,
    '{"maxAttempts":6,"maxEventAgeSeconds":86400,"initialDelaySeconds":30,"maxDelaySeconds":21600,"backoffMultiplier":2.0,"retryableStatusCodes":[408,425,429,500,502,503,504]}'::jsonb,
    owner_team_id,
    CASE WHEN status = 'ACTIVE' THEN 'ACTIVE' ELSE 'PAUSED' END,
    0,
    created_by,
    created_at,
    updated_at
FROM outbound_webhook_endpoints;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS source_event_id UUID;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS subscription_id UUID;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS endpoint_url_snapshot TEXT;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS secret_encrypted_snapshot TEXT;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS delivery_policy_snapshot JSONB;
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS lease_owner VARCHAR(128);
ALTER TABLE outbound_webhook_events ADD COLUMN IF NOT EXISTS lease_until TIMESTAMPTZ;
UPDATE outbound_webhook_events e SET source_event_id=e.event_id,subscription_id=s.id,endpoint_url_snapshot=p.target_url,secret_encrypted_snapshot=p.secret_encrypted,delivery_policy_snapshot=s.delivery_policy_json FROM outbound_webhook_subscriptions s JOIN outbound_webhook_endpoints p ON p.id=s.endpoint_id WHERE e.endpoint_id=s.endpoint_id AND e.subscription_id IS NULL;
ALTER TABLE outbound_webhook_events ALTER COLUMN source_event_id SET NOT NULL;
ALTER TABLE outbound_webhook_events ALTER COLUMN subscription_id SET NOT NULL;
ALTER TABLE outbound_webhook_events ALTER COLUMN endpoint_url_snapshot SET NOT NULL;
ALTER TABLE outbound_webhook_events ALTER COLUMN secret_encrypted_snapshot SET NOT NULL;
ALTER TABLE outbound_webhook_events ALTER COLUMN delivery_policy_snapshot SET NOT NULL;
ALTER TABLE outbound_webhook_events DROP CONSTRAINT IF EXISTS uq_owe_endpoint_event;
ALTER TABLE outbound_webhook_events ADD CONSTRAINT fk_owe_subscription FOREIGN KEY(subscription_id) REFERENCES outbound_webhook_subscriptions(id);
ALTER TABLE outbound_webhook_events DROP CONSTRAINT IF EXISTS chk_owe_status;
ALTER TABLE outbound_webhook_events ADD CONSTRAINT chk_owe_status CHECK(status IN ('PENDING','PROCESSING','DELIVERED','DEAD_LETTER'));
CREATE UNIQUE INDEX uq_owe_subscription_source_event ON outbound_webhook_events(subscription_id,source_event_id);
CREATE INDEX idx_owe_claim ON outbound_webhook_events(status,next_attempt_at,lease_until) WHERE status='PENDING';
ALTER TABLE outbound_webhook_delivery_attempts ADD COLUMN IF NOT EXISTS subscription_id UUID;
UPDATE outbound_webhook_delivery_attempts a SET subscription_id=e.subscription_id FROM outbound_webhook_events e WHERE a.event_id=e.id AND a.subscription_id IS NULL;
ALTER TABLE outbound_webhook_delivery_attempts ALTER COLUMN subscription_id SET NOT NULL;
ALTER TABLE outbound_webhook_delivery_attempts ADD CONSTRAINT fk_owda_subscription FOREIGN KEY(subscription_id) REFERENCES outbound_webhook_subscriptions(id);
ALTER TABLE outbound_webhook_endpoints DROP COLUMN IF EXISTS event_types;
ALTER TABLE outbound_webhook_endpoints DROP COLUMN IF EXISTS scope_process_definition_id;
ALTER TABLE outbound_webhook_endpoints DROP COLUMN IF EXISTS scope_team_id;
DROP TABLE IF EXISTS alert_notifications;
DROP TABLE IF EXISTS alert_rules;
DROP TABLE IF EXISTS notification_channels;
CREATE TABLE outbound_webhook_aggregations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL REFERENCES outbound_webhook_subscriptions(id) ON DELETE CASCADE,
    group_key VARCHAR(500) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    window_end TIMESTAMPTZ NOT NULL,
    event_count BIGINT NOT NULL DEFAULT 0,
    emitted BOOLEAN NOT NULL DEFAULT false,
    cooldown_until TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_owag_bucket UNIQUE(subscription_id,group_key,window_start)
);
CREATE INDEX idx_owag_expiry ON outbound_webhook_aggregations(window_end);


ALTER TABLE outbound_webhook_events
    ADD COLUMN IF NOT EXISTS timeout_ms_snapshot INTEGER;

UPDATE outbound_webhook_events event
SET timeout_ms_snapshot = endpoint.timeout_ms
FROM outbound_webhook_endpoints endpoint
WHERE endpoint.id = event.endpoint_id
  AND event.timeout_ms_snapshot IS NULL;

UPDATE outbound_webhook_events
SET timeout_ms_snapshot = 15000
WHERE timeout_ms_snapshot IS NULL;

ALTER TABLE outbound_webhook_events
    ALTER COLUMN timeout_ms_snapshot SET NOT NULL;

ALTER TABLE outbound_webhook_events
    DROP CONSTRAINT IF EXISTS chk_owe_timeout_ms;

ALTER TABLE outbound_webhook_events
    ADD CONSTRAINT chk_owe_timeout_ms
        CHECK (
            timeout_ms_snapshot >= 1000
            AND timeout_ms_snapshot <= 60000
        );

CREATE INDEX IF NOT EXISTS idx_owe_expired_lease
    ON outbound_webhook_events (
        lease_until
    )
    WHERE status = 'PROCESSING';

ALTER TABLE outbound_webhook_delivery_attempts
    DROP CONSTRAINT IF EXISTS
        outbound_webhook_delivery_attempts_event_id_fkey;

ALTER TABLE outbound_webhook_delivery_attempts
    DROP CONSTRAINT IF EXISTS fk_owda_event;

ALTER TABLE outbound_webhook_delivery_attempts
    ADD CONSTRAINT fk_owda_event
        FOREIGN KEY (event_id)
        REFERENCES outbound_webhook_events(id)
        ON DELETE RESTRICT;