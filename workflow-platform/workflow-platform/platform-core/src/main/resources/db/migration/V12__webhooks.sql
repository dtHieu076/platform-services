-- Thay thế toàn bộ nội dung file V12__webhooks.sql:

-- 1. Bảng webhook_subscriptions (Sửa kiểu dữ liệu event_types sang JSONB)
-- Sửa định nghĩa bảng webhook_subscriptions như sau:
CREATE TABLE webhook_subscriptions (
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id                  UUID          NOT NULL REFERENCES environments(id),
    target_url                      TEXT          NOT NULL,
    event_types                     JSONB         NOT NULL,
    scope_team_id                   UUID          REFERENCES teams(id),                  -- <-- BỔ SUNG DÒNG NÀY
    scope_process_definition_id     UUID          REFERENCES process_definitions(id),
    secret_encrypted                TEXT          NOT NULL,
    active                          BOOLEAN       NOT NULL DEFAULT true,
    created_by                      UUID          REFERENCES users(id),
    created_at                      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_webhook_subscriptions_environment ON webhook_subscriptions (environment_id);

-- 2. Bảng webhook_delivery_logs (Sửa tên cột và bổ sung cột attempt_number)
CREATE TABLE webhook_delivery_logs (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    webhook_subscription_id     UUID          NOT NULL REFERENCES webhook_subscriptions(id),
    event_type                  VARCHAR(100)  NOT NULL,
    payload                     TEXT          NOT NULL,
    http_status                 INTEGER,                                        -- <-- ĐỒNG BỘ TÊN CỘT
    success                     BOOLEAN       NOT NULL DEFAULT false,
    attempt_number              INTEGER       NOT NULL DEFAULT 1,               -- <-- BỔ SUNG CỘT
    error_message               TEXT,
    delivered_at                TIMESTAMPTZ   NOT NULL DEFAULT now()            -- <-- ĐỒNG BỘ TÊN CỘT
);

CREATE INDEX idx_webhook_delivery_logs_subscription ON webhook_delivery_logs (webhook_subscription_id);