<#
.SYNOPSIS
    Tao toan bo cau truc thu muc va file cho Report Platform:
    application*.properties (local/prod/common) va db/migration/*.sql (Flyway).

.DESCRIPTION
    Script nay sinh cau truc sau, bat dau tu thu muc hien tai (hoac -OutputRoot neu chi dinh):

    .
    |-- application.properties
    |-- application-local.properties
    |-- application-prod.properties
    |-- db
        |-- migration
            |-- V1__create_tenant.sql
            |-- V2__create_provider_registration.sql
            |-- ... (V1 -> V16, dung thu tu Flyway)

    Toan bo schema bam sat 03-report-platform-database-spec.md (PostgreSQL,
    UUID PK, JSONB, snake_case, multi-tenant shared-schema qua tenant_id).
    Cac tham chieu vong (report_definition <-> report_definition_version,
    incoming_data <-> report_job, report_job <-> report_result) duoc xu ly
    bang ALTER TABLE ... ADD CONSTRAINT o migration tao bang sau cung.

.PARAMETER OutputRoot
    Thu muc goc de sinh cau truc. Mac dinh la thu muc hien tai (.).

.EXAMPLE
    .\Generate-ReportPlatformConfig.ps1
    .\Generate-ReportPlatformConfig.ps1 -OutputRoot "C:\projects\report-platform-core\src\main\resources"
#>

[CmdletBinding()]
param(
    [string]$OutputRoot = "."
)

$ErrorActionPreference = "Stop"

function Write-TextFile {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][string]$Content
    )
    $dir = Split-Path -Path $Path -Parent
    if ($dir -and -not (Test-Path -Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
    }
    # UTF8 khong BOM de tranh loi parse tren Flyway/Spring Boot
    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Content, $utf8NoBom)
    Write-Host "  [OK] $Path"
}

$root = (Resolve-Path -Path $OutputRoot).ProviderPath
$migrationDir = Join-Path $root "db/migration"

Write-Host "Tao cau truc tai: $root"
Write-Host ""
Write-Host "== application*.properties =="

$application_properties = @'
# =========================================================================
# application.properties
# Cau hinh chung cho moi profile (local/prod). Cac gia tri nhay cam / khac
# nhau theo moi truong duoc dat trong application-{profile}.properties va
# override bang bien moi truong (xem application-prod.properties).
# =========================================================================

spring.application.name=report-platform-core

# Profile active mac dinh khi khong truyen -Dspring.profiles.active
spring.profiles.active=local

# -------------------------------------------------------------------------
# Datasource (PostgreSQL) - theo Quy uoc chung muc 1 cua spec database:
# He quan tri gia dinh PostgreSQL (JSONB, UUID, partial index)
# -------------------------------------------------------------------------
spring.datasource.driver-class-name=org.postgresql.Driver
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.idle-timeout=30000
spring.datasource.hikari.connection-timeout=20000
spring.datasource.hikari.pool-name=ReportPlatformHikariPool

# -------------------------------------------------------------------------
# JPA / Hibernate
# Flyway la nguon chan ly cho schema (db/migration) -> ddl-auto luon la
# "validate" o moi profile, KHONG bao gio dung "update"/"create".
# -------------------------------------------------------------------------
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.jdbc.time_zone=UTC
spring.jpa.properties.hibernate.format_sql=false
spring.jpa.properties.hibernate.jdbc.batch_size=50
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true

# -------------------------------------------------------------------------
# Flyway - khop voi cau truc db/migration/V{n}__{name}.sql
# -------------------------------------------------------------------------
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true
spring.flyway.validate-on-migrate=true

# -------------------------------------------------------------------------
# Jackson
# -------------------------------------------------------------------------
spring.jackson.default-property-inclusion=non_null
spring.jackson.serialization.write-dates-as-timestamps=false
spring.jackson.time-zone=UTC

# -------------------------------------------------------------------------
# Kafka - dung cho channel ASYNC (HTTP->SYNC, KAFKA->ASYNC, xem ghi chu
# dau spec database). Consumer group theo tenant_code namespace.
# -------------------------------------------------------------------------
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
spring.kafka.consumer.group-id=report-platform-core
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.trusted.packages=com.reportplatform.core.infrastructure.kafka.events
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
spring.kafka.producer.acks=all

# -------------------------------------------------------------------------
# Redis - dung cho QuotaService (token bucket rate-limit cho
# provider_registration.pull_rate_limit_per_min / consumer_registration.
# request_rate_limit_per_min, xem muc 5 spec database) va CacheService.
# -------------------------------------------------------------------------
spring.data.redis.host=${REDIS_HOST:localhost}
spring.data.redis.port=${REDIS_PORT:6379}
spring.data.redis.timeout=2000ms
spring.data.redis.lettuce.pool.max-active=16
spring.data.redis.lettuce.pool.max-idle=8
spring.data.redis.lettuce.pool.min-idle=2

# -------------------------------------------------------------------------
# JWT (Admin auth - AdminJwtAuthFilter / JwtTokenProvider)
# -------------------------------------------------------------------------
app.security.jwt.expiration-ms=3600000
app.security.jwt.issuer=report-platform-core

# -------------------------------------------------------------------------
# API Key (Provider/Consumer auth - ApiKeyAuthFilter / HashService)
# api_key_hash duoc luu mot chieu, KHONG bao gio luu plaintext (Quy uoc
# chung muc 1 spec database).
# -------------------------------------------------------------------------
app.security.api-key.hash-algorithm=SHA-256
app.security.api-key.prefix-length=12

# -------------------------------------------------------------------------
# Object Storage (report_template.file_storage_key, report_result.storage_key)
# -------------------------------------------------------------------------
app.storage.bucket=${OBJECT_STORAGE_BUCKET:report-platform}
app.storage.endpoint=${OBJECT_STORAGE_ENDPOINT:}
app.storage.region=${OBJECT_STORAGE_REGION:ap-southeast-1}

# -------------------------------------------------------------------------
# Retry/backoff default toan cuc (override per-tenant qua provider_registration
# hoac platform_config theo spec database muc 3.2 / 3.16)
# -------------------------------------------------------------------------
app.retry.max-attempts=3
app.retry.initial-backoff-ms=2000
app.retry.backoff-multiplier=2.0
app.retry.pull-timeout-ms=30000
app.retry.webhook-max-attempts=3

# -------------------------------------------------------------------------
# Result TTL mac dinh (report_result.ttl_expires_at, report_definition_version.
# result_ttl_seconds override theo tung version - spec database muc 3.6/3.13)
# -------------------------------------------------------------------------
app.result.ttl-seconds-default=86400

# -------------------------------------------------------------------------
# Scheduler (cleanup jobs - incoming_data TTL, report_result TTL, xem muc 5
# spec database)
# -------------------------------------------------------------------------
app.scheduler.incoming-data-cleanup.cron=0 */15 * * * *
app.scheduler.result-cleanup.cron=0 0 * * * *
app.scheduler.job-retry.cron=0 * * * * *

# -------------------------------------------------------------------------
# Actuator
# -------------------------------------------------------------------------
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=when-authorized
'@

Write-TextFile -Path (Join-Path $root "application.properties") -Content $application_properties

$application_local_properties = @'
# =========================================================================
# application-local.properties
# Profile cho moi truong local development.
# Kich hoat: -Dspring.profiles.active=local (hoac mac dinh, xem
# application.properties: spring.profiles.active=local)
# =========================================================================

# -------------------------------------------------------------------------
# Datasource (PostgreSQL local, vi du chay qua docker-compose)
# -------------------------------------------------------------------------
spring.datasource.url=jdbc:postgresql://localhost:5432/report_platform
spring.datasource.username=report_platform
spring.datasource.password=report_platform
spring.datasource.hikari.maximum-pool-size=10

# -------------------------------------------------------------------------
# JPA - bat log SQL de debug, khong dung trong prod
# -------------------------------------------------------------------------
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.generate_statistics=false

# -------------------------------------------------------------------------
# Flyway - cho phep clean trong local de tien test lai migration tu dau
# -------------------------------------------------------------------------
spring.flyway.clean-disabled=false

# -------------------------------------------------------------------------
# Kafka local (vi du chay qua docker-compose)
# -------------------------------------------------------------------------
spring.kafka.bootstrap-servers=localhost:9092

# -------------------------------------------------------------------------
# Redis local
# -------------------------------------------------------------------------
spring.data.redis.host=localhost
spring.data.redis.port=6379

# -------------------------------------------------------------------------
# JWT - secret demo, KHONG dung lai gia tri nay o prod
# -------------------------------------------------------------------------
app.security.jwt.secret=local-dev-only-secret-key-change-me-please-32bytes-min
app.security.jwt.expiration-ms=86400000

# -------------------------------------------------------------------------
# Object Storage local (vi du MinIO chay qua docker-compose)
# -------------------------------------------------------------------------
app.storage.endpoint=http://localhost:9000
app.storage.bucket=report-platform-local
app.storage.access-key=minioadmin
app.storage.secret-key=minioadmin

# -------------------------------------------------------------------------
# Logging
# -------------------------------------------------------------------------
logging.level.root=INFO
logging.level.com.reportplatform=DEBUG
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.orm.jdbc.bind=TRACE
logging.level.org.springframework.kafka=INFO

# -------------------------------------------------------------------------
# Actuator - mo rong endpoint cho debug local
# -------------------------------------------------------------------------
management.endpoints.web.exposure.include=*
management.endpoint.health.show-details=always

server.port=8080
'@

Write-TextFile -Path (Join-Path $root "application-local.properties") -Content $application_local_properties

$application_prod_properties = @'
# =========================================================================
# application-prod.properties
# Profile cho moi truong production.
# Kich hoat: -Dspring.profiles.active=prod hoac SPRING_PROFILES_ACTIVE=prod
# Moi gia tri nhay cam BAT BUOC truyen qua bien moi truong, KHONG hardcode.
# =========================================================================

# -------------------------------------------------------------------------
# Datasource (PostgreSQL) - shared database, shared schema (multi-tenant
# theo tenant_id, xem Quy uoc chung muc 1 spec database)
# -------------------------------------------------------------------------
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.hikari.maximum-pool-size=${DB_POOL_MAX_SIZE:30}
spring.datasource.hikari.minimum-idle=${DB_POOL_MIN_IDLE:10}

# -------------------------------------------------------------------------
# JPA - khong log SQL, khong show statistics o prod
# -------------------------------------------------------------------------
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.generate_statistics=false

# -------------------------------------------------------------------------
# Flyway - khong bao gio cho phep clean o prod
# -------------------------------------------------------------------------
spring.flyway.clean-disabled=true

# -------------------------------------------------------------------------
# Kafka prod cluster
# -------------------------------------------------------------------------
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS}
spring.kafka.security.protocol=${KAFKA_SECURITY_PROTOCOL:SASL_SSL}
spring.kafka.properties.sasl.mechanism=${KAFKA_SASL_MECHANISM:SCRAM-SHA-512}
spring.kafka.properties.sasl.jaas.config=${KAFKA_SASL_JAAS_CONFIG:}
spring.kafka.producer.retries=5
spring.kafka.producer.properties.enable.idempotence=true

# -------------------------------------------------------------------------
# Redis prod (token bucket rate-limit theo UC-CORE-09, xem muc 5 spec database)
# -------------------------------------------------------------------------
spring.data.redis.host=${REDIS_HOST}
spring.data.redis.port=${REDIS_PORT:6379}
spring.data.redis.password=${REDIS_PASSWORD:}
spring.data.redis.ssl.enabled=${REDIS_SSL_ENABLED:true}

# -------------------------------------------------------------------------
# JWT
# -------------------------------------------------------------------------
app.security.jwt.secret=${JWT_SECRET}
app.security.jwt.expiration-ms=${JWT_EXPIRATION_MS:3600000}

# -------------------------------------------------------------------------
# Object Storage prod
# -------------------------------------------------------------------------
app.storage.endpoint=${OBJECT_STORAGE_ENDPOINT}
app.storage.bucket=${OBJECT_STORAGE_BUCKET}
app.storage.region=${OBJECT_STORAGE_REGION:ap-southeast-1}
app.storage.access-key=${OBJECT_STORAGE_ACCESS_KEY}
app.storage.secret-key=${OBJECT_STORAGE_SECRET_KEY}

# -------------------------------------------------------------------------
# Logging
# -------------------------------------------------------------------------
logging.level.root=WARN
logging.level.com.reportplatform=INFO
logging.level.org.hibernate.SQL=WARN

# -------------------------------------------------------------------------
# Actuator - chi expose health/info, yeu cau xac thuc de xem chi tiet
# -------------------------------------------------------------------------
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.show-details=when-authorized

server.port=${SERVER_PORT:8080}
server.shutdown=graceful
spring.lifecycle.timeout-per-shutdown-phase=30s
'@

Write-TextFile -Path (Join-Path $root "application-prod.properties") -Content $application_prod_properties


Write-Host ""
Write-Host "== db/migration =="

$mig_V10__create_job_status_history_sql = @'
-- V10: job_status_history
CREATE TABLE job_status_history (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id      UUID         NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20)  NOT NULL,
    reason      TEXT,
    actor_type  VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_jsh_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT ck_jsh_actor_type CHECK (actor_type IN ('SYSTEM', 'CONSUMER', 'ADMIN'))
);

CREATE INDEX idx_jsh_job_id_created_at ON job_status_history (job_id, created_at);

COMMENT ON TABLE job_status_history IS 'Lịch sử chuyển trạng thái của report_job';
COMMENT ON COLUMN job_status_history.from_status IS 'NULL nếu là bản ghi tạo job đầu tiên';
COMMENT ON COLUMN job_status_history.actor_type IS 'Ai/cái gì gây ra transition';
'@

Write-TextFile -Path (Join-Path $migrationDir "V10__create_job_status_history.sql") -Content $mig_V10__create_job_status_history_sql

$mig_V11__create_retry_attempt_sql = @'
-- V11: retry_attempt
CREATE TABLE retry_attempt (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id          UUID         NOT NULL,
    attempt_type    VARCHAR(16)  NOT NULL,
    attempt_number  SMALLINT     NOT NULL,
    error_code      VARCHAR(32),
    error_message   TEXT,
    attempted_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    next_retry_at   TIMESTAMPTZ,

    CONSTRAINT fk_retry_attempt_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT ck_retry_attempt_type CHECK (attempt_type IN ('PULL', 'PUSH', 'WEBHOOK', 'STORAGE_UPLOAD'))
);

CREATE INDEX idx_retry_attempt_job_id_type ON retry_attempt (job_id, attempt_type);

COMMENT ON TABLE retry_attempt IS 'Lịch sử các lần retry pull/push/webhook/upload của 1 report_job';
COMMENT ON COLUMN retry_attempt.attempt_number IS 'Bắt đầu từ 1';
COMMENT ON COLUMN retry_attempt.error_code IS 'Ví dụ TIMEOUT, 5XX, CONNECTION_REFUSED';
COMMENT ON COLUMN retry_attempt.next_retry_at IS 'Lịch retry kế tiếp (nếu còn)';
'@

Write-TextFile -Path (Join-Path $migrationDir "V11__create_retry_attempt.sql") -Content $mig_V11__create_retry_attempt_sql

$mig_V12__create_dead_letter_record_sql = @'
-- V12: dead_letter_record
CREATE TABLE dead_letter_record (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id               UUID         NOT NULL,
    failed_step          VARCHAR(16)  NOT NULL,
    attempt_count        SMALLINT     NOT NULL,
    status               VARCHAR(16)  NOT NULL,
    discard_reason       TEXT,
    resolved_by_admin_id UUID,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at          TIMESTAMPTZ,

    CONSTRAINT fk_dlr_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT uq_dlr_job_id UNIQUE (job_id),
    CONSTRAINT ck_dlr_failed_step CHECK (failed_step IN ('PULL', 'PUSH', 'WEBHOOK', 'STORAGE_UPLOAD')),
    CONSTRAINT ck_dlr_status CHECK (status IN ('PENDING_REVIEW', 'RETRIED', 'DISCARDED'))
);

COMMENT ON TABLE dead_letter_record IS 'Một job chỉ có tối đa 1 DLQ record đang mở (UNIQUE job_id)';
COMMENT ON COLUMN dead_letter_record.discard_reason IS 'Nhập bởi Admin khi discard';
COMMENT ON COLUMN dead_letter_record.resolved_by_admin_id IS 'FK -> admin_user.id; FK chính thức được thêm ở V15';

-- Ghi chú spec: nếu muốn cho phép lịch sử nhiều record/job theo thời gian, thay UNIQUE(job_id) ở trên
-- bằng partial unique index: UNIQUE(job_id) WHERE status = 'PENDING_REVIEW'.
'@

Write-TextFile -Path (Join-Path $migrationDir "V12__create_dead_letter_record.sql") -Content $mig_V12__create_dead_letter_record_sql

$mig_V13__create_report_result_sql = @'
-- V13: report_result
CREATE TABLE report_result (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id          UUID         NOT NULL,
    storage_key     VARCHAR(512) NOT NULL,
    output_format   VARCHAR(8)   NOT NULL,
    file_size_bytes BIGINT       NOT NULL,
    checksum        VARCHAR(64),
    status          VARCHAR(16)  NOT NULL,
    ttl_expires_at  TIMESTAMPTZ  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_result_job
        FOREIGN KEY (job_id) REFERENCES report_job (id),
    CONSTRAINT uq_report_result_job_id UNIQUE (job_id),
    CONSTRAINT ck_report_result_status CHECK (status IN ('AVAILABLE', 'EXPIRED'))
);

CREATE INDEX idx_report_result_ttl_expires_at ON report_result (ttl_expires_at);
CREATE INDEX idx_report_result_status ON report_result (status);

COMMENT ON TABLE report_result IS 'Kết quả render của report_job (1-1 với job, chỉ có khi SUCCESS)';
COMMENT ON COLUMN report_result.storage_key IS 'Object Storage key';
COMMENT ON COLUMN report_result.ttl_expires_at IS 'Dùng cho UC-D08 cleanup';

-- Đóng tham chiếu vòng: thêm FK report_job.result_id -> report_result.id
ALTER TABLE report_job
    ADD CONSTRAINT fk_report_job_result
        FOREIGN KEY (result_id) REFERENCES report_result (id);
'@

Write-TextFile -Path (Join-Path $migrationDir "V13__create_report_result.sql") -Content $mig_V13__create_report_result_sql

$mig_V14__create_audit_log_sql = @'
-- V14: audit_log
CREATE TABLE audit_log (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id          UUID,
    actor_type         VARCHAR(16)  NOT NULL,
    actor_id           VARCHAR(128),
    action             VARCHAR(64)  NOT NULL,
    target_entity_type VARCHAR(32),
    target_entity_id   UUID,
    detail             JSONB,
    result             VARCHAR(8)   NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_audit_log_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT ck_audit_log_actor_type CHECK (actor_type IN ('ADMIN', 'CONSUMER', 'PROVIDER', 'SYSTEM')),
    CONSTRAINT ck_audit_log_result CHECK (result IN ('SUCCESS', 'FAIL'))
);

CREATE INDEX idx_audit_log_tenant_id_created_at ON audit_log (tenant_id, created_at);
CREATE INDEX idx_audit_log_action_created_at ON audit_log (action, created_at);

COMMENT ON TABLE audit_log IS 'Append-only audit log; cân nhắc partition theo tháng (created_at) khi dữ liệu lớn';
COMMENT ON COLUMN audit_log.tenant_id IS 'NULL cho action không gắn tenant cụ thể (vd thao tác Admin toàn cục)';
COMMENT ON COLUMN audit_log.actor_id IS 'Admin user id / API key prefix';
COMMENT ON COLUMN audit_log.action IS 'Ví dụ JOB_CANCELLED, TEMPLATE_PUBLISHED, DLQ_DISCARDED';
COMMENT ON COLUMN audit_log.target_entity_type IS 'Ví dụ report_job, report_definition_version';
COMMENT ON COLUMN audit_log.detail IS 'Payload rút gọn, không log data nhạy cảm đầy đủ';
'@

Write-TextFile -Path (Join-Path $migrationDir "V14__create_audit_log.sql") -Content $mig_V14__create_audit_log_sql

$mig_V15__create_admin_user_sql = @'
-- V15: admin_user (tối giản, phục vụ Admin UI)
CREATE TABLE admin_user (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username      VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_admin_user_username UNIQUE (username),
    CONSTRAINT ck_admin_user_role CHECK (role IN ('SUPER_ADMIN', 'OPERATOR')),
    CONSTRAINT ck_admin_user_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

COMMENT ON TABLE admin_user IS 'Tối giản, phục vụ Admin UI. Nếu tích hợp SSO/IdP nội bộ, bảng này có thể thay bằng external identity reference';

-- Đóng các FK trì hoãn từ V7 (report_share_permission.created_by) và V12 (dead_letter_record.resolved_by_admin_id)
ALTER TABLE report_share_permission
    ADD CONSTRAINT fk_rsp_created_by_admin
        FOREIGN KEY (created_by) REFERENCES admin_user (id);

ALTER TABLE dead_letter_record
    ADD CONSTRAINT fk_dlr_resolved_by_admin
        FOREIGN KEY (resolved_by_admin_id) REFERENCES admin_user (id);
'@

Write-TextFile -Path (Join-Path $migrationDir "V15__create_admin_user.sql") -Content $mig_V15__create_admin_user_sql

$mig_V16__create_platform_config_sql = @'
-- V16: platform_config
CREATE TABLE platform_config (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    config_key           VARCHAR(128) NOT NULL,
    config_value         JSONB        NOT NULL,
    tenant_id            UUID,
    description          TEXT,
    updated_by_admin_id  UUID,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_platform_config_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_platform_config_updated_by_admin
        FOREIGN KEY (updated_by_admin_id) REFERENCES admin_user (id),
    CONSTRAINT uq_platform_config_key_tenant UNIQUE (config_key, tenant_id)
);

COMMENT ON TABLE platform_config IS 'Cấu hình hệ thống, có thể global (tenant_id NULL) hoặc override theo tenant';
COMMENT ON COLUMN platform_config.config_key IS 'Ví dụ RETRY_MAX_ATTEMPTS, RETRY_INITIAL_BACKOFF_MS, RETRY_BACKOFF_MULTIPLIER, PULL_TIMEOUT_MS, RESULT_TTL_SECONDS_DEFAULT, OBJECT_STORAGE_BUCKET_DEFAULT, WEBHOOK_MAX_ATTEMPTS';
COMMENT ON COLUMN platform_config.config_value IS 'Giá trị (string/number/object tùy key)';
COMMENT ON COLUMN platform_config.tenant_id IS 'NULL = áp dụng toàn cục; có giá trị = override riêng cho tenant đó (ví dụ bucket riêng theo UC-A08)';

-- Lưu ý: UNIQUE(config_key, tenant_id) cho phép 1 key có bản global (tenant_id IS NULL)
-- cộng với nhiều bản override theo tenant, vì NULL không xung đột với UNIQUE trong PostgreSQL.
'@

Write-TextFile -Path (Join-Path $migrationDir "V16__create_platform_config.sql") -Content $mig_V16__create_platform_config_sql

$mig_V1__create_tenant_sql = @'
-- V1: tenant
CREATE TABLE tenant (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_code  VARCHAR(64)  NOT NULL,
    name         VARCHAR(255) NOT NULL,
    description  TEXT,
    status       VARCHAR(16)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_tenant_tenant_code UNIQUE (tenant_code),
    CONSTRAINT ck_tenant_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DEACTIVATED'))
);

COMMENT ON TABLE tenant IS 'Tenant gốc của hệ thống, có thể vừa là Provider vừa là Consumer';
'@

Write-TextFile -Path (Join-Path $migrationDir "V1__create_tenant.sql") -Content $mig_V1__create_tenant_sql

$mig_V2__create_provider_registration_sql = @'
-- V2: provider_registration
CREATE TABLE provider_registration (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id               UUID          NOT NULL,
    callback_url            VARCHAR(512)  NOT NULL,
    api_key_hash            VARCHAR(255)  NOT NULL,
    api_key_prefix          VARCHAR(12)   NOT NULL,
    max_attempts            SMALLINT,
    initial_backoff_ms      INT,
    backoff_multiplier      NUMERIC(3,1),
    timeout_ms              INT,
    pull_rate_limit_per_min INT           NOT NULL DEFAULT 60,
    max_payload_bytes       BIGINT        NOT NULL DEFAULT 5242880,
    status                  VARCHAR(16)   NOT NULL,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT fk_provider_registration_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_provider_registration_api_key_hash UNIQUE (api_key_hash),
    CONSTRAINT ck_provider_registration_status CHECK (status IN ('ACTIVE', 'REVOKED'))
);

CREATE INDEX idx_provider_registration_tenant_id ON provider_registration (tenant_id);

COMMENT ON TABLE provider_registration IS 'Đăng ký vai trò Provider của 1 tenant (expose Pull Callback, push data)';
COMMENT ON COLUMN provider_registration.callback_url IS 'Endpoint Pull Callback do Provider SDK expose';
COMMENT ON COLUMN provider_registration.max_attempts IS 'Override; NULL = dùng default toàn cục (3)';
COMMENT ON COLUMN provider_registration.initial_backoff_ms IS 'Override; NULL = default (2000)';
COMMENT ON COLUMN provider_registration.backoff_multiplier IS 'Override; NULL = default (2.0)';
COMMENT ON COLUMN provider_registration.timeout_ms IS 'Override; NULL = default (30000)';
COMMENT ON COLUMN provider_registration.pull_rate_limit_per_min IS 'Quota theo UC-CORE-09';
COMMENT ON COLUMN provider_registration.max_payload_bytes IS 'Mặc định 5MB';
'@

Write-TextFile -Path (Join-Path $migrationDir "V2__create_provider_registration.sql") -Content $mig_V2__create_provider_registration_sql

$mig_V3__create_consumer_registration_sql = @'
-- V3: consumer_registration
CREATE TABLE consumer_registration (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                  UUID         NOT NULL,
    api_key_hash               VARCHAR(255) NOT NULL,
    api_key_prefix             VARCHAR(12)  NOT NULL,
    request_rate_limit_per_min INT          NOT NULL DEFAULT 120,
    max_concurrent_jobs        INT          NOT NULL DEFAULT 20,
    max_jobs_per_day           INT          NOT NULL DEFAULT 5000,
    status                     VARCHAR(16)  NOT NULL,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_consumer_registration_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_consumer_registration_api_key_hash UNIQUE (api_key_hash),
    CONSTRAINT ck_consumer_registration_status CHECK (status IN ('ACTIVE', 'REVOKED'))
);

CREATE INDEX idx_consumer_registration_tenant_id ON consumer_registration (tenant_id);

COMMENT ON TABLE consumer_registration IS 'Đăng ký vai trò Consumer của 1 tenant (gọi report)';
'@

Write-TextFile -Path (Join-Path $migrationDir "V3__create_consumer_registration.sql") -Content $mig_V3__create_consumer_registration_sql

$mig_V4__create_report_template_sql = @'
-- V4: report_template
CREATE TABLE report_template (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                UUID         NOT NULL,
    file_storage_key         VARCHAR(512) NOT NULL,
    jrxml_checksum           VARCHAR(64)  NOT NULL,
    compiled_cache_key       VARCHAR(512),
    output_formats_supported JSONB        NOT NULL DEFAULT '["PDF"]',
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_template_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);

CREATE INDEX idx_report_template_tenant_id ON report_template (tenant_id);
CREATE INDEX idx_report_template_jrxml_checksum ON report_template (jrxml_checksum);

COMMENT ON TABLE report_template IS 'Template JasperReports (.jrxml) thuộc 1 tenant';
COMMENT ON COLUMN report_template.file_storage_key IS 'Đường dẫn .jrxml trên Object Storage';
COMMENT ON COLUMN report_template.jrxml_checksum IS 'SHA-256 của file, dùng để biết template đổi chưa (phục vụ cache compiled .jasper)';
COMMENT ON COLUMN report_template.compiled_cache_key IS 'Storage key của .jasper đã compile sẵn (cache)';
COMMENT ON COLUMN report_template.output_formats_supported IS 'Mảng format: ["PDF","XLSX","HTML"]';
'@

Write-TextFile -Path (Join-Path $migrationDir "V4__create_report_template.sql") -Content $mig_V4__create_report_template_sql

$mig_V5__create_report_definition_sql = @'
-- V5: report_definition
-- Lưu ý: report_definition.current_active_version_id tham chiếu report_definition_version,
-- nhưng report_definition_version lại tham chiếu ngược về report_definition (circular reference).
-- Giải pháp: tạo cột current_active_version_id tại đây KHÔNG kèm FK,
-- FK constraint được thêm ở V6 (sau khi bảng report_definition_version đã tồn tại).
CREATE TABLE report_definition (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                 UUID         NOT NULL,
    report_code               VARCHAR(128) NOT NULL,
    current_active_version_id UUID,
    status                    VARCHAR(16)  NOT NULL,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_definition_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_report_definition_tenant_report_code UNIQUE (tenant_id, report_code),
    CONSTRAINT ck_report_definition_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

COMMENT ON TABLE report_definition IS 'Định nghĩa report (owner tenant), có thể có nhiều version';
COMMENT ON COLUMN report_definition.report_code IS 'Định danh business, unique trong phạm vi tenant';
COMMENT ON COLUMN report_definition.current_active_version_id IS 'Trỏ tới version ACTIVE mới nhất; FK được thêm ở V6 do tham chiếu vòng';
'@

Write-TextFile -Path (Join-Path $migrationDir "V5__create_report_definition.sql") -Content $mig_V5__create_report_definition_sql

$mig_V6__create_report_definition_version_sql = @'
-- V6: report_definition_version
CREATE TABLE report_definition_version (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_definition_id     UUID         NOT NULL,
    version_number           VARCHAR(16)  NOT NULL,
    schema_json              JSONB        NOT NULL,
    template_id              UUID         NOT NULL,
    channel_default          VARCHAR(8),
    provider_registration_id UUID,
    default_output_format    VARCHAR(8)   NOT NULL DEFAULT 'PDF',
    result_ttl_seconds       INT,
    status                   VARCHAR(16)  NOT NULL,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at              TIMESTAMPTZ,

    CONSTRAINT fk_rdv_report_definition
        FOREIGN KEY (report_definition_id) REFERENCES report_definition (id),
    CONSTRAINT fk_rdv_template
        FOREIGN KEY (template_id) REFERENCES report_template (id),
    CONSTRAINT fk_rdv_provider_registration
        FOREIGN KEY (provider_registration_id) REFERENCES provider_registration (id),
    CONSTRAINT uq_rdv_report_definition_version_number UNIQUE (report_definition_id, version_number),
    CONSTRAINT ck_rdv_channel_default CHECK (channel_default IS NULL OR channel_default IN ('SYNC', 'ASYNC')),
    CONSTRAINT ck_rdv_status CHECK (status IN ('DRAFT', 'ACTIVE', 'DEPRECATED'))
);

CREATE INDEX idx_rdv_report_definition_id_status ON report_definition_version (report_definition_id, status);

COMMENT ON TABLE report_definition_version IS 'Lịch sử version của 1 report_definition (schema/template thay đổi theo thời gian)';
COMMENT ON COLUMN report_definition_version.version_number IS 'Dạng MAJOR.MINOR, ví dụ 1.3';
COMMENT ON COLUMN report_definition_version.schema_json IS 'Khai báo field/param: [{name, type, required, deprecatedSinceVersion}]';
COMMENT ON COLUMN report_definition_version.channel_default IS 'NULL = để AUTO tự quyết theo 5 tín hiệu';
COMMENT ON COLUMN report_definition_version.provider_registration_id IS 'NULL nếu data chỉ qua push không cố định 1 provider';
COMMENT ON COLUMN report_definition_version.result_ttl_seconds IS 'Override TTL kết quả; NULL = dùng default toàn cục';
COMMENT ON COLUMN report_definition_version.published_at IS 'Thời điểm chuyển ACTIVE';

-- Đóng tham chiếu vòng: thêm FK report_definition.current_active_version_id -> report_definition_version.id
ALTER TABLE report_definition
    ADD CONSTRAINT fk_report_definition_current_active_version
        FOREIGN KEY (current_active_version_id) REFERENCES report_definition_version (id);
'@

Write-TextFile -Path (Join-Path $migrationDir "V6__create_report_definition_version.sql") -Content $mig_V6__create_report_definition_version_sql

$mig_V7__create_report_share_permission_sql = @'
-- V7: report_share_permission
CREATE TABLE report_share_permission (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_tenant_id  UUID         NOT NULL,
    target_tenant_id UUID         NOT NULL,
    report_code      VARCHAR(128) NOT NULL,
    expires_at       TIMESTAMPTZ,
    created_by       UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_rsp_owner_tenant
        FOREIGN KEY (owner_tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_rsp_target_tenant
        FOREIGN KEY (target_tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_rsp_owner_target_report_code UNIQUE (owner_tenant_id, target_tenant_id, report_code)
);

CREATE INDEX idx_rsp_target_tenant_id ON report_share_permission (target_tenant_id);

COMMENT ON TABLE report_share_permission IS 'Chia sẻ report_definition của owner_tenant cho target_tenant';
COMMENT ON COLUMN report_share_permission.expires_at IS 'NULL = vô hạn';
COMMENT ON COLUMN report_share_permission.created_by IS 'FK -> admin user (nếu có bảng quản trị viên riêng); FK chính thức được thêm ở V15';
'@

Write-TextFile -Path (Join-Path $migrationDir "V7__create_report_share_permission.sql") -Content $mig_V7__create_report_share_permission_sql

$mig_V8__create_incoming_data_sql = @'
-- V8: incoming_data
-- Lưu ý: incoming_data.claimed_by_job_id tham chiếu report_job, nhưng report_job được tạo ở V9
-- (report_job không tham chiếu ngược incoming_data bằng FK — correlation_id chỉ là cột liên kết logic,
-- không phải FK). Vì vậy cột claimed_by_job_id được tạo KHÔNG kèm FK tại đây,
-- FK constraint được thêm ở V9 (sau khi bảng report_job đã tồn tại).
CREATE TABLE incoming_data (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    correlation_id    VARCHAR(128) NOT NULL,
    tenant_id         UUID         NOT NULL,
    report_code       VARCHAR(128) NOT NULL,
    payload           JSONB        NOT NULL,
    claimed_by_job_id UUID,
    received_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at        TIMESTAMPTZ  NOT NULL,

    CONSTRAINT fk_incoming_data_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_incoming_data_tenant_correlation UNIQUE (tenant_id, correlation_id)
);

CREATE INDEX idx_incoming_data_expires_at ON incoming_data (expires_at);

COMMENT ON TABLE incoming_data IS 'Cache tạm cho data push (Provider/Consumer push trước khi job claim)';
COMMENT ON COLUMN incoming_data.correlation_id IS 'Do Provider/Consumer cung cấp khi push';
COMMENT ON COLUMN incoming_data.payload IS 'Dữ liệu push (nếu lớn, lưu reference tới Object Storage thay vì inline)';
COMMENT ON COLUMN incoming_data.claimed_by_job_id IS 'Set khi 1 job đã dùng data này (UC-CORE-03); FK được thêm ở V9';
COMMENT ON COLUMN incoming_data.expires_at IS 'TTL ngắn (ví dụ 1 giờ) nếu chưa được job nào claim';
'@

Write-TextFile -Path (Join-Path $migrationDir "V8__create_incoming_data.sql") -Content $mig_V8__create_incoming_data_sql

$mig_V9__create_report_job_sql = @'
-- V9: report_job (bảng trung tâm — đại diện cho ReportRequest/Job)
CREATE TABLE report_job (
    id                           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                    UUID         NOT NULL,
    report_definition_version_id UUID         NOT NULL,
    correlation_id               VARCHAR(128),
    channel_requested            VARCHAR(8)   NOT NULL,
    channel_resolved             VARCHAR(8),
    auto_decision_reason         VARCHAR(64),
    params                       JSONB        NOT NULL,
    delivery_preference          JSONB,
    status                       VARCHAR(20)  NOT NULL,
    failure_reason               TEXT,
    result_id                    UUID,
    created_at                   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    started_at                   TIMESTAMPTZ,
    completed_at                 TIMESTAMPTZ,
    updated_at                   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_job_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_report_job_rdv
        FOREIGN KEY (report_definition_version_id) REFERENCES report_definition_version (id),
    CONSTRAINT ck_report_job_channel_requested CHECK (channel_requested IN ('AUTO', 'HTTP', 'KAFKA')),
    CONSTRAINT ck_report_job_channel_resolved CHECK (channel_resolved IS NULL OR channel_resolved IN ('HTTP', 'KAFKA')),
    CONSTRAINT ck_report_job_status CHECK (status IN (
        'PENDING', 'RESOLVING_DATA', 'PROCESSING', 'RENDERING',
        'AWAITING_RETRY', 'DEAD_LETTER', 'SUCCESS', 'FAILED', 'CANCELLED', 'CANCEL_REQUESTED'
    ))
);

CREATE INDEX idx_report_job_tenant_id_status ON report_job (tenant_id, status);
CREATE INDEX idx_report_job_correlation_id ON report_job (correlation_id);
CREATE INDEX idx_report_job_created_at ON report_job (created_at);
CREATE INDEX idx_report_job_rdv_id ON report_job (report_definition_version_id);

COMMENT ON TABLE report_job IS 'Bảng trung tâm — đại diện cho ReportRequest/Job. id chính là reportRequestId';
COMMENT ON COLUMN report_job.report_definition_version_id IS 'Snapshot version tại thời điểm tạo job';
COMMENT ON COLUMN report_job.correlation_id IS 'Liên kết tới incoming_data nếu có push trước';
COMMENT ON COLUMN report_job.channel_requested IS 'Giá trị Consumer truyền vào';
COMMENT ON COLUMN report_job.channel_resolved IS 'Giá trị thực tế sau khi UC-CORE-02 quyết định';
COMMENT ON COLUMN report_job.auto_decision_reason IS 'Tín hiệu nào match (audit, ví dụ RECORD_COUNT_EXCEEDED)';
COMMENT ON COLUMN report_job.params IS 'Tham số request gốc';
COMMENT ON COLUMN report_job.delivery_preference IS '{"webhookUrl": "...", "useKafkaTopic": true, "allowPolling": true}';
COMMENT ON COLUMN report_job.failure_reason IS 'Lý do khi FAILED';
COMMENT ON COLUMN report_job.started_at IS 'Khi chuyển khỏi PENDING';
COMMENT ON COLUMN report_job.completed_at IS 'Khi vào trạng thái terminal';

-- Đóng tham chiếu vòng: thêm FK incoming_data.claimed_by_job_id -> report_job.id
ALTER TABLE incoming_data
    ADD CONSTRAINT fk_incoming_data_claimed_by_job
        FOREIGN KEY (claimed_by_job_id) REFERENCES report_job (id);
'@

Write-TextFile -Path (Join-Path $migrationDir "V9__create_report_job.sql") -Content $mig_V9__create_report_job_sql


Write-Host ""
Write-Host "Hoan tat. Da tao 3 file application*.properties va 16 file migration Flyway (V1 -> V16)."
