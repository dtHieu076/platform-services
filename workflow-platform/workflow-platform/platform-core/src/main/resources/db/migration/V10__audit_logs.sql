-- audit_logs: append-only trail of every high-risk administrative action
-- (UC-20, UC-51). Never UPDATE or DELETE rows in this table.
CREATE TABLE audit_logs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id      UUID          REFERENCES environments(id),
    actor_type          VARCHAR(50)   NOT NULL,
    actor_user_id       UUID          REFERENCES users(id),
    actor_service_id    UUID          REFERENCES services(id),
    action              VARCHAR(255)  NOT NULL,
    resource_type       VARCHAR(100)  NOT NULL,
    resource_id         VARCHAR(255)  NOT NULL,
    resource_name       VARCHAR(255),
    before_state        JSONB,
    after_state         JSONB,
    reason              TEXT,
    ip_address          VARCHAR(45),
    user_agent          TEXT,
    request_id          VARCHAR(255),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_actor_user_created ON audit_logs (actor_user_id, created_at);
CREATE INDEX idx_audit_logs_resource ON audit_logs (resource_type, resource_id);
CREATE INDEX idx_audit_logs_action_created ON audit_logs (action, created_at);
CREATE INDEX idx_audit_logs_environment_created ON audit_logs (environment_id, created_at);
