-- notification_channels: outbound alert destinations (UC-57).
CREATE TABLE notification_channels (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id  UUID          NOT NULL REFERENCES environments(id),
    name            VARCHAR(255)  NOT NULL,
    channel_type    VARCHAR(50)   NOT NULL,
    config          JSONB         NOT NULL,
    enabled         BOOLEAN       NOT NULL DEFAULT true,
    created_by      UUID          REFERENCES users(id),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_channels_environment ON notification_channels (environment_id);

-- alert_rules: threshold-based alerting configuration (UC-56).
-- Sửa lại định nghĩa bảng alert_rules như sau:
CREATE TABLE alert_rules (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id              UUID          NOT NULL REFERENCES environments(id),
    name                        VARCHAR(255)  NOT NULL,
    metric_type                 VARCHAR(100)  NOT NULL,
    threshold_operator          VARCHAR(10)   NOT NULL,
    threshold_value             DECIMAL(18,4) NOT NULL,
    window_minutes              INTEGER       NOT NULL,
    notification_channel_id     UUID          NOT NULL REFERENCES notification_channels(id),
    owner_team_id               UUID          REFERENCES teams(id),
    extra_filters               JSONB,                    -- <-- BỔ SUNG DÒNG NÀY
    enabled                     BOOLEAN       NOT NULL DEFAULT true,
    created_by                  UUID          REFERENCES users(id),
    created_at                  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_alert_rules_environment ON alert_rules (environment_id);
CREATE INDEX idx_alert_rules_owner_team ON alert_rules (owner_team_id);

-- alert_notifications: dispatch history for triggered alert rules.
CREATE TABLE alert_notifications (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_rule_id     UUID          NOT NULL REFERENCES alert_rules(id),
    triggered_value   DECIMAL(18,4) NOT NULL,
    message           TEXT,
    sent_successfully BOOLEAN       NOT NULL DEFAULT false,
    error_message     TEXT,
    triggered_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_alert_notifications_rule ON alert_notifications (alert_rule_id);
