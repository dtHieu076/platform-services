-- Align service credential persistence with the current integration domain.
-- This migration preserves lifecycle fields from V8 and fields used by the
-- current ServiceCredential domain model.

ALTER TABLE service_credentials
    RENAME COLUMN client_id TO api_key_prefix;

ALTER TABLE service_credentials
    ADD COLUMN label VARCHAR(255);

ALTER TABLE service_credentials
    ADD COLUMN issued_by UUID;

-- Existing V8 rows represent service credentials.
UPDATE service_credentials
SET credential_type = 'api_key'
WHERE credential_type IS NULL
   OR btrim(credential_type) = '';

ALTER TABLE service_credentials
    ALTER COLUMN credential_type SET DEFAULT 'api_key';

ALTER TABLE service_credentials
    ALTER COLUMN credential_type SET NOT NULL;

-- Normalize lifecycle state from the existing revocation timestamp.
UPDATE service_credentials
SET status = CASE
    WHEN revoked_at IS NOT NULL THEN 'revoked'
    WHEN expires_at IS NOT NULL AND expires_at <= now() THEN 'expired'
    ELSE 'active'
END
WHERE status IS NULL
   OR btrim(status) = '';

ALTER TABLE service_credentials
    ALTER COLUMN status SET DEFAULT 'active';

ALTER TABLE service_credentials
    ALTER COLUMN status SET NOT NULL;

ALTER TABLE service_credentials
    DROP CONSTRAINT IF EXISTS uq_service_credentials_client_id;

ALTER TABLE service_credentials
    ADD CONSTRAINT uq_service_credentials_api_key_prefix
        UNIQUE (api_key_prefix);

CREATE INDEX IF NOT EXISTS idx_service_credentials_prefix_status
    ON service_credentials (api_key_prefix, status);

-- Keep topic_id as the relational identity and add topic_name as the
-- authorization snapshot used by the current integration domain.
ALTER TABLE service_topic_permissions
    ADD COLUMN topic_name VARCHAR(255);

UPDATE service_topic_permissions permission
SET topic_name = topic.name
FROM topics topic
WHERE topic.id = permission.topic_id
  AND permission.topic_name IS NULL;

ALTER TABLE service_topic_permissions
    ALTER COLUMN topic_name SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_stp_service_active
    ON service_topic_permissions (service_id)
    WHERE revoked_at IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_stp_active_service_topic
    ON service_topic_permissions (service_id, topic_id)
    WHERE revoked_at IS NULL;