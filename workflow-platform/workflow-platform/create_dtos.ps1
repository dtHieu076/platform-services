# Script PowerShell ghi de file Flyway SQL migration phien ban V1__initial_schema.sql
# Phien ban fix loi cú phap Here-String bang cach loai bo toan bo lenh PowerShell ben trong chuoi SQL

$scriptDir = $PSScriptRoot
if ([string]::IsNullOrEmpty($scriptDir)) {
    $scriptDir = $pwd.Path
}

$sqlPath = [System.IO.Path]::GetFullPath((Join-Path $scriptDir "platform-core/src/main/resources/db/migration/V1__initial_schema.sql"))

# Đảm bảo thư mục cha tồn tại
$sqlDir = Split-Path $sqlPath -Parent
if (-not (Test-Path $sqlDir)) {
    $null = New-Item -ItemType Directory -Path $sqlDir -Force
}

$sqlContent = @'
-- ============================================================================
-- WORKFLOW PLATFORM — INITIAL DB SCHEMA MIGRATION (PostgreSQL)
-- v1.0.0
-- ============================================================================

-- Enable pgcrypto extension to support gen_random_uuid() for primary keys
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ==========================================
-- 1. GROUP: ENVIRONMENT & SYSTEM CONFIG
-- ==========================================

CREATE TABLE environments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    description TEXT,
    is_production BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 2. GROUP: TEAMS, ROLES & USERS
-- ==========================================

CREATE TABLE teams (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    description TEXT,
    is_system_role BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    auth_type VARCHAR(50) NOT NULL, -- local / sso
    sso_subject VARCHAR(255),
    password_hash VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'active', -- active / disabled
    last_login_at TIMESTAMPTZ,
    failed_login_count INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    created_by UUID, -- Self reference populated post creation
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ
);

ALTER TABLE users ADD CONSTRAINT fk_users_created_by FOREIGN KEY (created_by) REFERENCES users(id);

CREATE TABLE user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    role_id UUID NOT NULL REFERENCES roles(id),
    granted_by UUID NOT NULL REFERENCES users(id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_team_scopes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    team_id UUID NOT NULL REFERENCES teams(id),
    granted_by UUID NOT NULL REFERENCES users(id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE system_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID REFERENCES environments(id),
    config_group VARCHAR(100) NOT NULL, -- infrastructure, engine, security, communication
    config_key VARCHAR(255) NOT NULL,
    config_value TEXT NOT NULL,
    is_secret BOOLEAN NOT NULL DEFAULT FALSE,
    version INTEGER NOT NULL DEFAULT 1,
    previous_value TEXT,
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 3. GROUP: PROCESS DEFINITIONS & BPMN VERSIONS
-- ==========================================

CREATE TABLE process_definitions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    camunda_process_key VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    owner_team_id UUID REFERENCES teams(id),
    status VARCHAR(50) NOT NULL, -- active / suspended / archived
    latest_version INTEGER NOT NULL DEFAULT 1,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    archived_at TIMESTAMPTZ,
    archived_by UUID REFERENCES users(id),
    archived_reason TEXT
);

CREATE TABLE process_definition_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_definition_id UUID NOT NULL REFERENCES process_definitions(id),
    version_number INTEGER NOT NULL,
    camunda_deployment_id VARCHAR(255) NOT NULL,
    camunda_definition_id VARCHAR(255) NOT NULL,
    bpmn_content TEXT NOT NULL,
    bpmn_hash VARCHAR(64) NOT NULL,
    deploy_source VARCHAR(50) NOT NULL, -- manual / cicd
    migration_policy VARCHAR(50), -- keep_old / migrate
    deployed_by UUID REFERENCES users(id),
    deployed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    change_summary TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE process_tags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_definition_id UUID NOT NULL REFERENCES process_definitions(id),
    tag VARCHAR(100) NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 4. GROUP: INTEGRATED SATELLITE SERVICES & CREDENTIALS
-- ==========================================

CREATE TABLE services (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    name VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    description TEXT,
    owner_team_id UUID REFERENCES teams(id),
    status VARCHAR(50) NOT NULL DEFAULT 'inactive', -- inactive / active / suspended
    communication_mode VARCHAR(50) NOT NULL DEFAULT 'rest_polling', -- rest_polling / kafka
    kafka_command_topic VARCHAR(255),
    kafka_result_topic VARCHAR(255),
    max_concurrent_tasks INTEGER,
    max_tasks_per_second DECIMAL(10,2),
    last_heartbeat_at TIMESTAMPTZ,
    connection_status VARCHAR(50) NOT NULL DEFAULT 'offline', -- online / offline
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE service_credentials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id UUID NOT NULL REFERENCES services(id),
    credential_type VARCHAR(50) NOT NULL, -- api_key / oauth2_client
    client_id VARCHAR(255) NOT NULL UNIQUE,
    client_secret_hash VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'active', -- active / revoked
    issued_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    revoked_by UUID REFERENCES users(id),
    last_used_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE service_process_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id UUID NOT NULL REFERENCES services(id),
    process_definition_id UUID NOT NULL REFERENCES process_definitions(id),
    granted_by UUID NOT NULL REFERENCES users(id),
    granted_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

-- ==========================================
-- 5. TOPICS & TOPICS CONFIGURATION
-- ==========================================

CREATE TABLE topics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    owner_team_id UUID REFERENCES teams(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE topic_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic_id UUID NOT NULL REFERENCES topics(id),
    lock_timeout_ms INTEGER NOT NULL DEFAULT 300000,
    retry_max_count INTEGER NOT NULL DEFAULT 3,
    retry_backoff_strategy VARCHAR(50) NOT NULL DEFAULT 'fixed', -- fixed / exponential
    retry_initial_interval_ms INTEGER NOT NULL DEFAULT 5000,
    retry_backoff_multiplier DECIMAL(4,2) DEFAULT 2.00,
    retry_max_interval_ms INTEGER,
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE service_topic_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id UUID NOT NULL REFERENCES services(id),
    topic_id UUID NOT NULL REFERENCES topics(id),
    granted_by UUID NOT NULL REFERENCES users(id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 6. GROUP: PROCESS INSTANCES (Shadow Records)
-- ==========================================

CREATE TABLE process_instances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    camunda_instance_id VARCHAR(255) NOT NULL UNIQUE,
    process_definition_id UUID NOT NULL REFERENCES process_definitions(id),
    process_version INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL, -- running / suspended / completed / terminated / incident
    started_by_type VARCHAR(50) NOT NULL, -- user / service / external_system
    started_by_user_id UUID REFERENCES users(id),
    started_by_service_id UUID REFERENCES services(id),
    started_by_external_key VARCHAR(255),
    business_key VARCHAR(255),
    initial_variables JSONB,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ,
    terminate_reason TEXT,
    terminated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE instance_variables_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id UUID NOT NULL REFERENCES process_instances(id),
    variable_name VARCHAR(255) NOT NULL,
    old_value JSONB,
    new_value JSONB NOT NULL,
    change_reason TEXT NOT NULL,
    changed_by UUID NOT NULL REFERENCES users(id),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE instance_token_moves (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id UUID NOT NULL REFERENCES process_instances(id),
    from_activity_id VARCHAR(255) NOT NULL,
    from_activity_name VARCHAR(255),
    to_activity_id VARCHAR(255) NOT NULL,
    to_activity_name VARCHAR(255),
    move_reason TEXT NOT NULL,
    moved_by UUID NOT NULL REFERENCES users(id),
    moved_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    camunda_operation_id VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 7. GROUP: EXTERNAL TASKS & INCIDENTS
-- ==========================================

CREATE TABLE external_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    camunda_task_id VARCHAR(255) NOT NULL UNIQUE,
    process_instance_id UUID NOT NULL REFERENCES process_instances(id),
    topic_id UUID REFERENCES topics(id),
    activity_id VARCHAR(255) NOT NULL,
    activity_name VARCHAR(255),
    status VARCHAR(50) NOT NULL, -- pending / locked / completed / failed / bpmn_error_thrown
    locked_by_service_id UUID REFERENCES services(id),
    lock_expiry_time TIMESTAMPTZ,
    worker_instance_id VARCHAR(255),
    retry_count INTEGER NOT NULL DEFAULT 0,
    retry_remaining INTEGER,
    error_message TEXT,
    error_details TEXT,
    completed_at TIMESTAMPTZ,
    processing_duration_ms INTEGER,
    error_code VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE incidents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    camunda_incident_id VARCHAR(255) NOT NULL UNIQUE,
    process_instance_id UUID REFERENCES process_instances(id),
    external_task_id UUID REFERENCES external_tasks(id),
    topic_id UUID REFERENCES topics(id),
    incident_type VARCHAR(100) NOT NULL,
    incident_message TEXT,
    status VARCHAR(50) NOT NULL,
    retry_attempts INTEGER NOT NULL DEFAULT 0,
    last_retry_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES users(id),
    resolution_note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE incident_comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id UUID NOT NULL REFERENCES incidents(id),
    comment TEXT NOT NULL,
    commented_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 8. GROUP: NOTIFICATION & ALERT RULES
-- ==========================================

CREATE TABLE notification_channels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    channel_type VARCHAR(50) NOT NULL, -- email / slack / webhook / pagerduty
    config JSONB NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE alert_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID REFERENCES environments(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    metric_type VARCHAR(100) NOT NULL, -- incident_count / instance_duration / task_pending_count / service_offline
    condition_operator VARCHAR(20) NOT NULL, -- gt / lt / gte / lte / eq
    threshold_value DECIMAL(15,4) NOT NULL,
    evaluation_window_minutes INTEGER,
    scope_process_id UUID REFERENCES process_definitions(id),
    scope_service_id UUID REFERENCES services(id),
    scope_topic_id UUID REFERENCES topics(id),
    notification_channel_id UUID NOT NULL REFERENCES notification_channels(id),
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    cooldown_minutes INTEGER NOT NULL DEFAULT 30,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE alert_notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_rule_id UUID NOT NULL REFERENCES alert_rules(id),
    triggered_value DECIMAL(15,4) NOT NULL,
    delivery_status VARCHAR(50) NOT NULL, -- sent / failed / suppressed
    delivery_error TEXT,
    triggered_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 9. GROUP: SYSTEM WEBHOOK SUBSCRIPTIONS
-- ==========================================

CREATE TABLE webhook_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID REFERENCES environments(id),
    name VARCHAR(255) NOT NULL,
    target_url TEXT NOT NULL,
    secret_hash VARCHAR(255),
    subscribed_events JSONB NOT NULL, -- ["instance.completed", "incident.opened"]
    scope_process_ids JSONB, -- ["proc-uuid-1"]
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    retry_max_attempts INTEGER NOT NULL DEFAULT 3,
    retry_backoff_ms INTEGER NOT NULL DEFAULT 5000,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE webhook_delivery_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    webhook_subscription_id UUID NOT NULL REFERENCES webhook_subscriptions(id),
    event_type VARCHAR(100) NOT NULL,
    event_payload JSONB NOT NULL,
    http_status_code INTEGER,
    response_body TEXT,
    attempt_number INTEGER NOT NULL DEFAULT 1,
    is_success BOOLEAN NOT NULL,
    error_message TEXT,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ==========================================
-- 10. BACKGROUND JOBS & OPERATOR AUDIT LOG
-- ==========================================

CREATE TABLE background_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_type VARCHAR(50) NOT NULL, -- bulk_retry / instance_migrate / config_restore / report_export
    status VARCHAR(50) NOT NULL DEFAULT 'queued', -- queued / running / completed / failed
    payload JSONB NOT NULL,
    result JSONB,
    error_message TEXT,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID REFERENCES environments(id),
    actor_type VARCHAR(50) NOT NULL, -- user / service / system
    actor_user_id UUID REFERENCES users(id),
    actor_service_id UUID REFERENCES services(id),
    action VARCHAR(255) NOT NULL, -- process.deploy, instance.terminate, variable.update...
    resource_type VARCHAR(100) NOT NULL, -- process_definition, process_instance, incident, user...
    resource_id VARCHAR(255) NOT NULL,
    resource_name VARCHAR(255),
    before_state JSONB,
    after_state JSONB,
    reason TEXT,
    ip_address VARCHAR(45),
    user_agent TEXT,
    request_id VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- INDEXES OPTIMIZATIONS
-- ============================================================================

-- Unique Indexes
CREATE UNIQUE INDEX idx_system_configs_unique_key ON system_configs (environment_id, config_group, config_key);
CREATE UNIQUE INDEX idx_process_definitions_unique_key ON process_definitions (environment_id, camunda_process_key) WHERE archived_at IS NULL;
CREATE UNIQUE INDEX idx_process_definition_versions_num ON process_definition_versions (process_definition_id, version_number);
CREATE UNIQUE INDEX idx_process_tags_unique_tag ON process_tags (process_definition_id, tag);
CREATE UNIQUE INDEX idx_services_unique_name ON services (environment_id, name) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX idx_topics_unique_name ON topics (environment_id, name);
CREATE UNIQUE INDEX idx_topic_configs_unique_topic ON topic_configs (topic_id);
CREATE UNIQUE INDEX idx_service_topic_permissions_unique ON service_topic_permissions (service_id, topic_id) WHERE revoked_at IS NULL;
CREATE UNIQUE INDEX idx_service_process_permissions_unique ON service_process_permissions (service_id, process_definition_id) WHERE revoked_at IS NULL;
CREATE UNIQUE INDEX idx_user_roles_unique_role ON user_roles (user_id, role_id) WHERE revoked_at IS NULL;
CREATE UNIQUE INDEX idx_user_team_scopes_unique_team ON user_team_scopes (user_id, team_id) WHERE revoked_at IS NULL;

-- General Query Performance Indexes
CREATE INDEX idx_process_instances_env_status ON process_instances (environment_id, status);
CREATE INDEX idx_process_instances_def_status ON process_instances (process_definition_id, status);
CREATE INDEX idx_process_instances_business_key ON process_instances (business_key);
CREATE INDEX idx_process_instances_service_start ON process_instances (started_by_service_id);
CREATE INDEX idx_external_tasks_topic_status ON external_tasks (topic_id, status);
CREATE INDEX idx_external_tasks_instance ON external_tasks (process_instance_id);
CREATE INDEX idx_external_tasks_service_lock ON external_tasks (locked_by_service_id, status);
CREATE INDEX idx_incidents_instance_status ON incidents (process_instance_id, status);
CREATE INDEX idx_incidents_topic_status ON incidents (topic_id, status);
CREATE INDEX idx_incidents_status_created ON incidents (status, created_at);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_user_id, created_at);
CREATE INDEX idx_audit_logs_resource ON audit_logs (resource_type, resource_id);
CREATE INDEX idx_audit_logs_action ON audit_logs (action, created_at);
CREATE INDEX idx_webhook_delivery_sent ON webhook_delivery_logs (webhook_subscription_id, sent_at);
CREATE INDEX idx_webhook_delivery_success ON webhook_delivery_logs (is_success, sent_at);
CREATE INDEX idx_background_jobs_type_status ON background_jobs (job_type, status);

-- ============================================================================
-- REFERENCE / SEED DATA
-- ============================================================================

INSERT INTO roles (id, name, display_name, description, is_system_role, created_at, updated_at) VALUES 
('a0000000-0000-0000-0000-000000000001', 'platform_admin', 'Platform Admin', 'Full system privileges and configurations access across all scopes.', true, NOW(), NOW()),
('b0000000-0000-0000-0000-000000000002', 'process_owner', 'Process Owner', 'Manage, deploy, and inspect processes within authorized team scopes.', true, NOW(), NOW()),
('c0000000-0000-0000-0000-000000000003', 'operator', 'Operator', 'Perform system recovery, resolve incidents, retry tasks and toggle instances execution states.', true, NOW(), NOW()),
('d0000000-0000-0000-0000-000000000004', 'viewer', 'Viewer', 'Read-only access to portal interfaces, diagnostics dashboard, and execution trails.', true, NOW(), NOW());
'@

# Ghi de file initial Flyway migration voi ma hoa UTF-8 khong BOM
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($sqlPath, $sqlContent, $utf8NoBom)
Write-Host "Da tao va thiet lap thanh cong file Flyway migration SQL ban dau tai: $sqlPath" -ForegroundColor Cyan