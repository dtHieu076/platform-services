-- services: satellite services allowed to integrate with the platform (UC-33).
-- created_by references users, created later in V9; omitted as a foreign
-- key for the same forward-reference reason documented in V2.
CREATE TABLE services (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id          UUID           NOT NULL REFERENCES environments(id),
    name                    VARCHAR(255)   NOT NULL,
    display_name            VARCHAR(255)   NOT NULL,
    description             TEXT,
    owner_team_id           UUID           REFERENCES teams(id),
    status                  VARCHAR(50)    NOT NULL DEFAULT 'inactive',
    communication_mode      VARCHAR(50)    NOT NULL DEFAULT 'rest_polling',
    kafka_command_topic     VARCHAR(255),
    kafka_result_topic      VARCHAR(255),
    max_concurrent_tasks    INTEGER,
    max_tasks_per_second    DECIMAL(10,2),
    last_heartbeat_at       TIMESTAMPTZ,
    connection_status       VARCHAR(50)    NOT NULL DEFAULT 'offline',
    created_by              UUID,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    deleted_at               TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_services_env_name
    ON services (environment_id, name)
    WHERE deleted_at IS NULL;

-- service_credentials: API key / OAuth2 client credential lifecycle (UC-34).
CREATE TABLE service_credentials (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id          UUID           NOT NULL REFERENCES services(id),
    credential_type     VARCHAR(50)    NOT NULL,
    client_id           VARCHAR(255)   NOT NULL,
    secret_hash         VARCHAR(255)   NOT NULL,
    status              VARCHAR(50)    NOT NULL DEFAULT 'active',
    issued_at           TIMESTAMPTZ    NOT NULL DEFAULT now(),
    expires_at          TIMESTAMPTZ,
    revoked_at          TIMESTAMPTZ,
    revoked_by          UUID,

    CONSTRAINT uq_service_credentials_client_id UNIQUE (client_id)
);

CREATE INDEX idx_service_credentials_service_status ON service_credentials (service_id, status);

-- service_topic_permissions: which job types a service may consume (UC-35).
CREATE TABLE service_topic_permissions (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id    UUID           NOT NULL REFERENCES services(id),
    topic_id      UUID           NOT NULL REFERENCES topics(id),
    granted_by    UUID,                                                 -- <-- BỔ SUNG
    granted_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    revoked_at    TIMESTAMPTZ
);

CREATE INDEX idx_stp_service ON service_topic_permissions (service_id);
CREATE INDEX idx_stp_topic ON service_topic_permissions (topic_id);

-- service_process_permissions: which process definitions a service may start.
CREATE TABLE service_process_permissions (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id                UUID           NOT NULL REFERENCES services(id),
    process_definition_id     UUID           NOT NULL REFERENCES process_definitions(id),
    granted_by                UUID,                                                 -- <-- BỔ SUNG
    granted_at                TIMESTAMPTZ    NOT NULL DEFAULT now(),
    revoked_at                TIMESTAMPTZ
);

CREATE INDEX idx_spp_service ON service_process_permissions (service_id);
CREATE INDEX idx_spp_process_definition ON service_process_permissions (process_definition_id);
