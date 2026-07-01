-- webhook_subscriptions: outbound event notifications for external systems
-- (UC-68). secret_encrypted holds a two-way encrypted signing secret (see
-- 03-database-spec-v2.md section 3.10 technical debt note), used to compute
-- the outbound HMAC signature.
CREATE TABLE webhook_subscriptions (
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id                  UUID          NOT NULL REFERENCES environments(id),
    target_url                      TEXT          NOT NULL,
    event_types                     TEXT          NOT NULL,
    secret_encrypted                TEXT          NOT NULL,
    scope_process_definition_id     UUID          REFERENCES process_definitions(id),
    active                          BOOLEAN       NOT NULL DEFAULT true,
    created_by                      UUID          REFERENCES users(id),
    created_at                      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_webhook_subscriptions_environment ON webhook_subscriptions (environment_id);

-- webhook_delivery_logs: per-attempt delivery outcome, used for troubleshooting.
CREATE TABLE webhook_delivery_logs (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    webhook_subscription_id     UUID          NOT NULL REFERENCES webhook_subscriptions(id),
    event_type                  VARCHAR(100)  NOT NULL,
    payload                     TEXT          NOT NULL,
    response_status             INTEGER,
    success                     BOOLEAN       NOT NULL DEFAULT false,
    error_message               TEXT,
    attempted_at                TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_webhook_delivery_logs_subscription ON webhook_delivery_logs (webhook_subscription_id);
