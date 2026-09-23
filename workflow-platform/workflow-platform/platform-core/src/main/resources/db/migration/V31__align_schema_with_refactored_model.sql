-- Align the accumulated PostgreSQL schema with the persistence model after refactoring.
-- Legacy columns are retained. New columns are backfilled only where a deterministic mapping exists.

-- Background jobs
ALTER TABLE background_job_items
    ADD COLUMN job_id UUID;
UPDATE background_job_items SET job_id = background_job_id WHERE job_id IS NULL;
ALTER TABLE background_job_items ALTER COLUMN job_id SET NOT NULL;
CREATE INDEX idx_background_job_items_job_id ON background_job_items (job_id);

ALTER TABLE background_jobs
    ADD COLUMN matched_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN affected_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN failed_count INTEGER NOT NULL DEFAULT 0;

-- Password reset persistence introduced by the refactored identity-access model
CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX uq_password_reset_tokens_hash ON password_reset_tokens (token_hash);
CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id);
CREATE INDEX idx_password_reset_tokens_expiry ON password_reset_tokens (expires_at);

-- Incident model
ALTER TABLE incident_comments
    ADD COLUMN content TEXT,
    ADD COLUMN created_by UUID;
UPDATE incident_comments
SET content = comment,
    created_by = commented_by
WHERE content IS NULL OR created_by IS NULL;
ALTER TABLE incident_comments
    ALTER COLUMN content SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;
ALTER TABLE incident_comments
    ADD CONSTRAINT fk_incident_comments_created_by FOREIGN KEY (created_by) REFERENCES users(id);

ALTER TABLE incidents
    ADD COLUMN process_definition_id UUID,
    ADD COLUMN zeebe_job_key BIGINT,
    ADD COLUMN element_id VARCHAR(255);
ALTER TABLE incidents
    ADD CONSTRAINT fk_incidents_process_definition FOREIGN KEY (process_definition_id) REFERENCES process_definitions(id);

-- Integration service health read/write model
ALTER TABLE service_health_checks
    ADD COLUMN status VARCHAR(50),
    ADD COLUMN message TEXT,
    ADD COLUMN metadata JSONB;
UPDATE service_health_checks
SET status = CASE WHEN success THEN 'up' ELSE 'down' END,
    message = error_detail
WHERE status IS NULL;
ALTER TABLE service_health_checks ALTER COLUMN status SET NOT NULL;
ALTER TABLE service_health_checks
    ALTER COLUMN method DROP NOT NULL,
    ALTER COLUMN success DROP NOT NULL,
    ALTER COLUMN latency_ms DROP NOT NULL;

-- Job read model introduced by refactoring
ALTER TABLE jobs
    ADD COLUMN environment_id UUID,
    ADD COLUMN process_definition_id UUID,
    ADD COLUMN process_key VARCHAR(255),
    ADD COLUMN business_key VARCHAR(255),
    ADD COLUMN topic_name VARCHAR(255),
    ADD COLUMN element_id VARCHAR(255),
    ADD COLUMN element_name VARCHAR(255),
    ADD COLUMN locked_by_service_name VARCHAR(255),
    ADD COLUMN variables JSONB;
UPDATE jobs
SET element_id = activity_id,
    element_name = activity_name
WHERE element_id IS NULL;
ALTER TABLE jobs
    ADD CONSTRAINT fk_jobs_environment FOREIGN KEY (environment_id) REFERENCES environments(id),
    ADD CONSTRAINT fk_jobs_process_definition FOREIGN KEY (process_definition_id) REFERENCES process_definitions(id);

-- Notification model
ALTER TABLE alert_rules ADD COLUMN comparison_operator VARCHAR(50);
UPDATE alert_rules SET comparison_operator = threshold_operator WHERE comparison_operator IS NULL;
ALTER TABLE alert_rules ALTER COLUMN comparison_operator SET NOT NULL;

ALTER TABLE notification_channels
    ADD COLUMN type VARCHAR(50),
    ADD COLUMN config_json TEXT;
UPDATE notification_channels
SET type = channel_type,
    config_json = config::text
WHERE type IS NULL OR config_json IS NULL;
ALTER TABLE notification_channels
    ALTER COLUMN type SET NOT NULL,
    ALTER COLUMN config_json SET NOT NULL;

ALTER TABLE webhook_delivery_logs
    ADD COLUMN environment_id UUID,
    ADD COLUMN payload_json TEXT,
    ADD COLUMN status VARCHAR(50),
    ADD COLUMN attempt_count INTEGER;
UPDATE webhook_delivery_logs log
SET environment_id = subscription.environment_id,
    payload_json = log.payload,
    status = CASE WHEN log.success THEN 'delivered' ELSE 'failed' END,
    attempt_count = log.attempt_number
FROM webhook_subscriptions subscription
WHERE subscription.id = log.webhook_subscription_id;
ALTER TABLE webhook_delivery_logs
    ALTER COLUMN environment_id SET NOT NULL,
    ALTER COLUMN payload_json SET NOT NULL,
    ALTER COLUMN status SET NOT NULL,
    ALTER COLUMN attempt_count SET NOT NULL;
ALTER TABLE webhook_delivery_logs
    ADD CONSTRAINT fk_webhook_delivery_logs_environment FOREIGN KEY (environment_id) REFERENCES environments(id);

ALTER TABLE webhook_subscriptions
    ADD COLUMN event_types_json TEXT,
    ADD COLUMN description TEXT;
UPDATE webhook_subscriptions
SET event_types_json = event_types::text
WHERE event_types_json IS NULL;
ALTER TABLE webhook_subscriptions ALTER COLUMN event_types_json SET NOT NULL;

-- Process-instance persistence model
ALTER TABLE process_instances
    ADD COLUMN process_key VARCHAR(255),
    ADD COLUMN variables JSONB;
UPDATE process_instances
SET process_key = zeebe_process_instance_key::text,
    variables = initial_variables
WHERE process_key IS NULL;
ALTER TABLE process_instances ALTER COLUMN process_key SET NOT NULL;

ALTER TABLE process_instance_elements
    ADD COLUMN activated_at TIMESTAMPTZ,
    ADD COLUMN completed_at TIMESTAMPTZ;
UPDATE process_instance_elements
SET activated_at = entered_at,
    completed_at = exited_at
WHERE activated_at IS NULL;
ALTER TABLE process_instance_elements ALTER COLUMN activated_at SET NOT NULL;

ALTER TABLE process_instance_variables ADD COLUMN variable_value JSONB;
UPDATE process_instance_variables SET variable_value = current_value WHERE variable_value IS NULL;
ALTER TABLE process_instance_variables ALTER COLUMN variable_value SET NOT NULL;

-- Topic model
ALTER TABLE topics ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'active';

ALTER TABLE topic_configs
    ADD COLUMN max_retry_count INTEGER,
    ADD COLUMN retry_backoff_millis BIGINT,
    ADD COLUMN retry_timeout_millis BIGINT;
UPDATE topic_configs
SET max_retry_count = retry_max_count,
    retry_backoff_millis = retry_initial_interval_ms::BIGINT,
    retry_timeout_millis = lock_timeout_ms::BIGINT
WHERE max_retry_count IS NULL;
ALTER TABLE topic_configs
    ALTER COLUMN max_retry_count SET NOT NULL,
    ALTER COLUMN retry_backoff_millis SET NOT NULL,
    ALTER COLUMN retry_timeout_millis SET NOT NULL;
