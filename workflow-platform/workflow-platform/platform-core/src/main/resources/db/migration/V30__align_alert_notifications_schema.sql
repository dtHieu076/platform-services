ALTER TABLE alert_notifications
    ADD COLUMN environment_id UUID,
    ADD COLUMN payload_json JSONB;

UPDATE alert_notifications notification
SET environment_id = rule.environment_id
FROM alert_rules rule
WHERE rule.id = notification.alert_rule_id;

UPDATE alert_notifications
SET payload_json = jsonb_build_object(
    'triggeredValue', triggered_value,
    'message', message,
    'sentSuccessfully', sent_successfully,
    'errorMessage', error_message
);

ALTER TABLE alert_notifications
    ALTER COLUMN environment_id SET NOT NULL,
    ALTER COLUMN payload_json SET NOT NULL;

ALTER TABLE alert_notifications
    ADD CONSTRAINT fk_alert_notifications_environment
        FOREIGN KEY (environment_id)
        REFERENCES environments(id);

CREATE INDEX idx_alert_notifications_environment
    ON alert_notifications (environment_id);