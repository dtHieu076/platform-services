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

COMMENT ON TABLE audit_log IS 'Append-only audit log; cÃ¢n nháº¯c partition theo thÃ¡ng (created_at) khi dá»¯ liá»‡u lá»›n';
COMMENT ON COLUMN audit_log.tenant_id IS 'NULL cho action khÃ´ng gáº¯n tenant cá»¥ thá»ƒ (vd thao tÃ¡c Admin toÃ n cá»¥c)';
COMMENT ON COLUMN audit_log.actor_id IS 'Admin user id / API key prefix';
COMMENT ON COLUMN audit_log.action IS 'VÃ­ dá»¥ JOB_CANCELLED, TEMPLATE_PUBLISHED, DLQ_DISCARDED';
COMMENT ON COLUMN audit_log.target_entity_type IS 'VÃ­ dá»¥ report_job, report_definition_version';
COMMENT ON COLUMN audit_log.detail IS 'Payload rÃºt gá»n, khÃ´ng log data nháº¡y cáº£m Ä‘áº§y Ä‘á»§';