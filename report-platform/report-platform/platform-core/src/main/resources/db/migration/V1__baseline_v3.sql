-- =============================================================================
-- V1__baseline_v3.sql
-- Baseline schema đồng bộ 100% với các JPA entity v3 (report-platform-core).
-- Sinh từ: *JpaEntity + BaseJpaEntity (id, created_at, updated_at).
-- Dùng cho: DB dev sạch. Thay thế toàn bộ V1..V24 cũ (đã lỗi thời).
-- Yêu cầu Postgres 13+ (gen_random_uuid từ pgcrypto/pg13 core).
-- =============================================================================

CREATE TABLE tenant (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_code                 VARCHAR(32)  NOT NULL,
    name                        VARCHAR(255) NOT NULL,
    description                 VARCHAR(1000),
    status                      VARCHAR(16)  NOT NULL,
    request_rate_limit_per_min  INTEGER      NOT NULL,
    max_concurrent_jobs         INTEGER      NOT NULL,
    max_jobs_per_day            INTEGER      NOT NULL,
    s3_bucket                   VARCHAR(255),
    CONSTRAINT uk_tenant_code UNIQUE (tenant_code)
);

CREATE TABLE admin_user (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    username        VARCHAR(32)  NOT NULL,
    display_name    VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(16)  NOT NULL,
    status          VARCHAR(16)  NOT NULL,
    failed_attempts INTEGER      NOT NULL,
    CONSTRAINT uk_admin_username UNIQUE (username)
);

CREATE TABLE platform_config (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    config_key   VARCHAR(128)  NOT NULL,
    config_value VARCHAR(4000) NOT NULL,
    value_type   VARCHAR(16)   NOT NULL,
    description  VARCHAR(500),
    CONSTRAINT uk_platform_config_key UNIQUE (config_key)
);

CREATE TABLE consumer_registration (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id           UUID         NOT NULL,
    consumer_code       VARCHAR(64)  NOT NULL,
    name                VARCHAR(255) NOT NULL,
    description         VARCHAR(1000),
    api_key_hash        VARCHAR(255) NOT NULL,
    api_key_prefix      VARCHAR(12)  NOT NULL,
    webhook_url         VARCHAR(500),
    webhook_secret_hash VARCHAR(255),
    status              VARCHAR(16)  NOT NULL,
    CONSTRAINT uk_consumer_api_key_prefix UNIQUE (api_key_prefix),
    CONSTRAINT uk_consumer_tenant_code UNIQUE (tenant_id, consumer_code),
    CONSTRAINT fk_consumer_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
CREATE INDEX idx_consumer_tenant  ON consumer_registration (tenant_id);
CREATE INDEX idx_consumer_status  ON consumer_registration (status);

CREATE TABLE provider_registration (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id              UUID         NOT NULL,
    provider_code          VARCHAR(64)  NOT NULL,
    name                   VARCHAR(255) NOT NULL,
    description            VARCHAR(1000),
    api_key_hash           VARCHAR(255) NOT NULL,
    api_key_prefix         VARCHAR(12)  NOT NULL,
    retry_strategy         VARCHAR(16)  NOT NULL,
    retry_max_attempts     INTEGER      NOT NULL,
    retry_initial_delay_ms BIGINT       NOT NULL,
    retry_max_delay_ms     BIGINT       NOT NULL,
    callback_url           VARCHAR(500),
    status                 VARCHAR(16)  NOT NULL,
    CONSTRAINT uk_provider_api_key_prefix UNIQUE (api_key_prefix),
    CONSTRAINT uk_provider_tenant_code UNIQUE (tenant_id, provider_code),
    CONSTRAINT fk_provider_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
CREATE INDEX idx_provider_tenant ON provider_registration (tenant_id);
CREATE INDEX idx_provider_status ON provider_registration (status);

CREATE TABLE report_definition (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id   UUID         NOT NULL,
    report_code VARCHAR(64)  NOT NULL,
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    CONSTRAINT uk_reportdef_tenant_code UNIQUE (tenant_id, report_code),
    CONSTRAINT fk_reportdef_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
CREATE INDEX idx_reportdef_tenant ON report_definition (tenant_id);

CREATE TABLE report_definition_version (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    definition_id       UUID        NOT NULL,
    version_number      INTEGER     NOT NULL,
    template_id         UUID        NOT NULL,
    template_checksum   VARCHAR(64) NOT NULL,
    status              VARCHAR(16) NOT NULL,
    channel_default     VARCHAR(8)  NOT NULL,
    template_complexity VARCHAR(8)  NOT NULL,
    CONSTRAINT uk_reportdefver_def_number UNIQUE (definition_id, version_number),
    CONSTRAINT fk_reportdefver_definition FOREIGN KEY (definition_id) REFERENCES report_definition (id)
);
CREATE INDEX idx_reportdefver_definition ON report_definition_version (definition_id);
CREATE INDEX idx_reportdefver_status     ON report_definition_version (status);

CREATE TABLE report_definition_parameter_binding (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version_id       UUID         NOT NULL,
    order_index      INTEGER      NOT NULL,
    jrxml_param_name VARCHAR(128) NOT NULL,
    json_path        VARCHAR(500),
    required         BOOLEAN      NOT NULL,
    CONSTRAINT fk_binding_version FOREIGN KEY (version_id) REFERENCES report_definition_version (id)
);
CREATE INDEX idx_binding_version ON report_definition_parameter_binding (version_id);

CREATE TABLE report_template (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id      UUID          NOT NULL,
    template_code  VARCHAR(64)   NOT NULL,
    name           VARCHAR(255)  NOT NULL,
    description    VARCHAR(1000),
    output_formats VARCHAR(128)  NOT NULL,
    checksum       VARCHAR(64)   NOT NULL,
    storage_key    VARCHAR(1024) NOT NULL,
    CONSTRAINT uk_template_tenant_code UNIQUE (tenant_id, template_code),
    CONSTRAINT fk_template_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
CREATE INDEX idx_template_tenant   ON report_template (tenant_id);
CREATE INDEX idx_template_checksum ON report_template (checksum);

CREATE TABLE report_template_parameter (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    template_id        UUID         NOT NULL,
    order_index        INTEGER      NOT NULL,
    name               VARCHAR(128) NOT NULL,
    type               VARCHAR(16)  NOT NULL,
    description        VARCHAR(500),
    required           BOOLEAN      NOT NULL,
    default_value_expr VARCHAR(1000),
    CONSTRAINT fk_template_param_template FOREIGN KEY (template_id) REFERENCES report_template (id)
);
CREATE INDEX idx_template_param_template ON report_template_parameter (template_id);

CREATE TABLE report_job (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id           UUID         NOT NULL,
    consumer_id         UUID         NOT NULL,
    definition_id       UUID         NOT NULL,
    version_id          UUID         NOT NULL,
    version_number      INTEGER      NOT NULL,
    template_id         UUID         NOT NULL,
    template_checksum   VARCHAR(64)  NOT NULL,
    correlation_id      VARCHAR(128) NOT NULL,
    output_format       VARCHAR(8)   NOT NULL,
    channel             VARCHAR(8)   NOT NULL,
    channel_reason      VARCHAR(500),
    status              VARCHAR(16)  NOT NULL,
    last_failure_reason VARCHAR(2000),
    max_retry_attempts  INTEGER      NOT NULL,
    submitted_at        TIMESTAMPTZ  NOT NULL,
    completed_at        TIMESTAMPTZ,
    CONSTRAINT fk_job_tenant   FOREIGN KEY (tenant_id)   REFERENCES tenant (id),
    CONSTRAINT fk_job_consumer FOREIGN KEY (consumer_id) REFERENCES consumer_registration (id)
);
CREATE INDEX idx_job_tenant      ON report_job (tenant_id);
CREATE INDEX idx_job_consumer    ON report_job (consumer_id);
CREATE INDEX idx_job_definition  ON report_job (definition_id);
CREATE INDEX idx_job_status      ON report_job (status);
CREATE INDEX idx_job_correlation ON report_job (tenant_id, correlation_id);
CREATE INDEX idx_job_submitted   ON report_job (submitted_at);

CREATE TABLE report_job_status_history (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    job_id      UUID        NOT NULL,
    order_index INTEGER     NOT NULL,
    from_status VARCHAR(16),
    to_status   VARCHAR(16) NOT NULL,
    note        VARCHAR(500),
    changed_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_job_history_job FOREIGN KEY (job_id) REFERENCES report_job (id)
);
CREATE INDEX idx_job_history_job ON report_job_status_history (job_id);

CREATE TABLE report_job_retry_attempt (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    job_id         UUID        NOT NULL,
    attempt_number INTEGER     NOT NULL,
    failure_reason VARCHAR(2000),
    attempted_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_job_retry_job FOREIGN KEY (job_id) REFERENCES report_job (id)
);
CREATE INDEX idx_job_retry_job ON report_job_retry_attempt (job_id);

CREATE TABLE report_result (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    job_id        UUID          NOT NULL,
    storage_key   VARCHAR(1024) NOT NULL,
    size_bytes    BIGINT        NOT NULL,
    content_type  VARCHAR(128)  NOT NULL,
    checksum      VARCHAR(64)   NOT NULL,
    output_format VARCHAR(8)    NOT NULL,
    rendered_at   TIMESTAMPTZ   NOT NULL,
    expires_at    TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uk_result_job UNIQUE (job_id),
    CONSTRAINT fk_result_job FOREIGN KEY (job_id) REFERENCES report_job (id)
);
CREATE INDEX idx_result_expires ON report_result (expires_at);

CREATE TABLE report_job_dead_letter (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    job_id              UUID        NOT NULL,
    tenant_id           UUID        NOT NULL,
    last_failure_reason VARCHAR(2000),
    total_attempts      INTEGER     NOT NULL,
    dead_lettered_at    TIMESTAMPTZ NOT NULL,
    resolved            BOOLEAN     NOT NULL,
    CONSTRAINT fk_dlq_job    FOREIGN KEY (job_id)    REFERENCES report_job (id),
    CONSTRAINT fk_dlq_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);
CREATE INDEX idx_dlq_tenant   ON report_job_dead_letter (tenant_id);
CREATE INDEX idx_dlq_resolved ON report_job_dead_letter (resolved);
CREATE INDEX idx_dlq_job      ON report_job_dead_letter (job_id);

CREATE TABLE incoming_data (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    tenant_id          UUID         NOT NULL,
    provider_id        UUID         NOT NULL,
    correlation_id     VARCHAR(128) NOT NULL,
    payload_json       TEXT         NOT NULL,
    payload_size_bytes INTEGER      NOT NULL,
    status             VARCHAR(16)  NOT NULL,
    received_at        TIMESTAMPTZ  NOT NULL,
    expires_at         TIMESTAMPTZ  NOT NULL,
    claimed_by_job_id  UUID,
    claimed_at         TIMESTAMPTZ,
    consumed_at        TIMESTAMPTZ,
    CONSTRAINT fk_incdata_tenant   FOREIGN KEY (tenant_id)   REFERENCES tenant (id),
    CONSTRAINT fk_incdata_provider FOREIGN KEY (provider_id) REFERENCES provider_registration (id)
);
CREATE INDEX idx_incdata_tenant_corr    ON incoming_data (tenant_id, correlation_id);
CREATE INDEX idx_incdata_status_expires ON incoming_data (status, expires_at);
CREATE INDEX idx_incdata_provider       ON incoming_data (provider_id);

CREATE TABLE share_permission (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    owner_tenant_id   UUID        NOT NULL,
    grantee_tenant_id UUID        NOT NULL,
    definition_id     UUID        NOT NULL,
    permission_type   VARCHAR(16) NOT NULL,
    status            VARCHAR(16) NOT NULL,
    granted_at        TIMESTAMPTZ NOT NULL,
    revoked_at        TIMESTAMPTZ,
    CONSTRAINT fk_share_owner      FOREIGN KEY (owner_tenant_id)   REFERENCES tenant (id),
    CONSTRAINT fk_share_grantee    FOREIGN KEY (grantee_tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_share_definition FOREIGN KEY (definition_id)     REFERENCES report_definition (id)
);
CREATE INDEX idx_share_owner            ON share_permission (owner_tenant_id);
CREATE INDEX idx_share_grantee          ON share_permission (grantee_tenant_id);
CREATE INDEX idx_share_definition       ON share_permission (definition_id);
CREATE INDEX idx_share_grantee_def_status ON share_permission (grantee_tenant_id, definition_id, status);

CREATE TABLE audit_log (
    id            UUID         PRIMARY KEY,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    occurred_at   TIMESTAMPTZ NOT NULL,
    actor_type    VARCHAR(16) NOT NULL,
    actor_id      UUID,
    actor_label   VARCHAR(128),
    action        VARCHAR(64) NOT NULL,
    result        VARCHAR(16) NOT NULL,
    target_type   VARCHAR(32),
    target_id     UUID,
    error_code    VARCHAR(64),
    metadata_json TEXT
);
CREATE INDEX idx_audit_occurred ON audit_log (occurred_at);
CREATE INDEX idx_audit_action   ON audit_log (action, occurred_at);
