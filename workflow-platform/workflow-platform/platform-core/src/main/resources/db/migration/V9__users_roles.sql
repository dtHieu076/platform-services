-- users: AdminUI accounts (UC-48).
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)  NOT NULL,
    display_name    VARCHAR(255)  NOT NULL,
    password_hash   VARCHAR(255)  NOT NULL,
    status          VARCHAR(50)   NOT NULL DEFAULT 'active',
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at      TIMESTAMPTZ,

    CONSTRAINT uq_users_email UNIQUE (email)
);

-- roles: fixed set of role definitions (UC-49), seeded below (see 4.1 of
-- 03-database-spec-v2.md).
CREATE TABLE roles (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(100)  NOT NULL,
    display_name    VARCHAR(255)  NOT NULL,
    description     TEXT,

    CONSTRAINT uq_roles_name UNIQUE (name)
);

-- user_roles: many-to-many assignment of roles to users (UC-49).
CREATE TABLE user_roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID   NOT NULL REFERENCES users(id),
    role_id     UUID   NOT NULL REFERENCES roles(id),

    CONSTRAINT uq_user_roles_user_role UNIQUE (user_id, role_id)
);

CREATE INDEX idx_user_roles_user ON user_roles (user_id);

-- user_team_scopes: scope-based access restriction (UC-50).
CREATE TABLE user_team_scopes (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID   NOT NULL REFERENCES users(id),
    team_id     UUID   NOT NULL REFERENCES teams(id),

    CONSTRAINT uq_user_team_scopes_user_team UNIQUE (user_id, team_id)
);

CREATE INDEX idx_user_team_scopes_user ON user_team_scopes (user_id);

-- Wire the forward references left as plain columns in earlier migrations,
-- now that the users table exists.
ALTER TABLE system_configs
    ADD CONSTRAINT fk_system_configs_updated_by FOREIGN KEY (updated_by) REFERENCES users(id);

ALTER TABLE process_definitions
    ADD CONSTRAINT fk_process_definitions_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    ADD CONSTRAINT fk_process_definitions_archived_by FOREIGN KEY (archived_by) REFERENCES users(id);

ALTER TABLE process_definition_versions
    ADD CONSTRAINT fk_pdv_deployed_by FOREIGN KEY (deployed_by) REFERENCES users(id);

ALTER TABLE process_tags
    ADD CONSTRAINT fk_process_tags_created_by FOREIGN KEY (created_by) REFERENCES users(id);

ALTER TABLE process_instances
    ADD CONSTRAINT fk_process_instances_started_by_user FOREIGN KEY (started_by_user_id) REFERENCES users(id),
    ADD CONSTRAINT fk_process_instances_started_by_service FOREIGN KEY (started_by_service_id) REFERENCES services(id),
    ADD CONSTRAINT fk_process_instances_terminated_by FOREIGN KEY (terminated_by) REFERENCES users(id);

ALTER TABLE process_instance_elements
    ADD CONSTRAINT fk_pie_assignee_service FOREIGN KEY (assignee_service_id) REFERENCES services(id);

ALTER TABLE instance_token_moves
    ADD CONSTRAINT fk_itm_moved_by FOREIGN KEY (moved_by) REFERENCES users(id);

ALTER TABLE jobs
    ADD CONSTRAINT fk_jobs_locked_by_service FOREIGN KEY (locked_by_service_id) REFERENCES services(id);

ALTER TABLE incidents
    ADD CONSTRAINT fk_incidents_resolved_by FOREIGN KEY (resolved_by) REFERENCES users(id);

ALTER TABLE incident_comments
    ADD CONSTRAINT fk_incident_comments_commented_by FOREIGN KEY (commented_by) REFERENCES users(id);

ALTER TABLE topics
    ADD CONSTRAINT fk_topics_owner_team FOREIGN KEY (owner_team_id) REFERENCES teams(id);

ALTER TABLE topic_configs
    ADD CONSTRAINT fk_topic_configs_updated_by FOREIGN KEY (updated_by) REFERENCES users(id);

ALTER TABLE services
    ADD CONSTRAINT fk_services_created_by FOREIGN KEY (created_by) REFERENCES users(id);

ALTER TABLE service_credentials
    ADD CONSTRAINT fk_service_credentials_revoked_by FOREIGN KEY (revoked_by) REFERENCES users(id);

-- Seed data: default roles (03-database-spec-v2.md section 4.1).
INSERT INTO roles (name, display_name, description) VALUES
    ('platform_admin', 'Platform Admin', 'Full control over the entire platform'),
    ('process_owner',  'Process Owner',  'Manages processes within owned scope'),
    ('operator',       'Operator',       'Operates: view, retry incidents, suspend/resume instances'),
    ('viewer',         'Viewer',         'Read-only access');
