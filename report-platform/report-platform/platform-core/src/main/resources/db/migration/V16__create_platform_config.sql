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

COMMENT ON TABLE platform_config IS 'Cáº¥u hÃ¬nh há»‡ thá»‘ng, cÃ³ thá»ƒ global (tenant_id NULL) hoáº·c override theo tenant';
COMMENT ON COLUMN platform_config.config_key IS 'VÃ­ dá»¥ RETRY_MAX_ATTEMPTS, RETRY_INITIAL_BACKOFF_MS, RETRY_BACKOFF_MULTIPLIER, PULL_TIMEOUT_MS, RESULT_TTL_SECONDS_DEFAULT, OBJECT_STORAGE_BUCKET_DEFAULT, WEBHOOK_MAX_ATTEMPTS';
COMMENT ON COLUMN platform_config.config_value IS 'GiÃ¡ trá»‹ (string/number/object tÃ¹y key)';
COMMENT ON COLUMN platform_config.tenant_id IS 'NULL = Ã¡p dá»¥ng toÃ n cá»¥c; cÃ³ giÃ¡ trá»‹ = override riÃªng cho tenant Ä‘Ã³ (vÃ­ dá»¥ bucket riÃªng theo UC-A08)';

-- LÆ°u Ã½: UNIQUE(config_key, tenant_id) cho phÃ©p 1 key cÃ³ báº£n global (tenant_id IS NULL)
-- cá»™ng vá»›i nhiá»u báº£n override theo tenant, vÃ¬ NULL khÃ´ng xung Ä‘á»™t vá»›i UNIQUE trong PostgreSQL.