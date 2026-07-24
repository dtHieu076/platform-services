
-- 1. Bảng users (Bổ sung cột last_login_at)
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)  NOT NULL,
    display_name    VARCHAR(255)  NOT NULL,
    password_hash   VARCHAR(255)  NOT NULL,
    status          VARCHAR(50)   NOT NULL DEFAULT 'active',
    last_login_at   TIMESTAMPTZ,                                            -- <-- BỔ SUNG
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at      TIMESTAMPTZ,

    CONSTRAINT uq_users_email UNIQUE (email)
);

-- 2. Bảng roles (Sử dụng "name" làm Khóa chính tương tự như định nghĩa trong Java @Id)
CREATE TABLE roles (
    name            VARCHAR(50) PRIMARY KEY,                                -- <-- ĐỒNG BỘ @Id
    display_name    VARCHAR(255)  NOT NULL,
    description     TEXT
);

-- 3. Bảng user_roles (Ánh xạ qua cột role_name thay vì role_id)
CREATE TABLE user_roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id),
    role_name   VARCHAR(50) NOT NULL REFERENCES roles(name),                -- <-- ĐỒNG BỘ
    granted_by  UUID,
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_user_roles_user_role UNIQUE (user_id, role_name)
);

CREATE INDEX idx_user_roles_user ON user_roles (user_id);

-- 4. Bảng user_team_scopes (Bổ sung hai cột granted_by và granted_at)
CREATE TABLE user_team_scopes (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID   NOT NULL REFERENCES users(id),
    team_id     UUID   NOT NULL REFERENCES teams(id),
    granted_by  UUID,                                                       -- <-- BỔ SUNG
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),                         -- <-- BỔ SUNG

    CONSTRAINT uq_user_team_scopes_user_team UNIQUE (user_id, team_id)
);

CREATE INDEX idx_user_team_scopes_user ON user_team_scopes (user_id);

-- 5. Ràng buộc các Khóa ngoại liên kết muộn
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

-- Gieo dữ liệu quyền mặc định
INSERT INTO roles (name, display_name, description) VALUES
    ('platform_admin', 'Platform Admin', 'Full control over the entire platform'),
    ('process_owner',  'Process Owner',  'Manages processes within owned scope'),
    ('operator',       'Operator',       'Operates: view, retry incidents, suspend/resume instances'),
    ('viewer',         'Viewer',         'Read-only access');