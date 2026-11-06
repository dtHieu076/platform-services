-- User có thể tạo nhiều LLM provider (OpenAI, Ollama, Azure, custom)
-- và chỉ được ACTIVE 1 tại 1 thời điểm mỗi environment.
-- API key được mã hoá AES-256-GCM trước khi lưu.

CREATE TABLE llm_provider_configs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id      UUID          NOT NULL REFERENCES environments(id),
    name                VARCHAR(100)  NOT NULL,       -- tên gợi nhớ, vd "GPT-4o Prod"
    provider            VARCHAR(50)   NOT NULL,       -- openai|ollama|azure-openai|custom
    base_url            VARCHAR(2048),                -- NULL → dùng default theo provider
    model               VARCHAR(128)  NOT NULL,       -- vd "gpt-4o-mini"
    api_key_encrypted   TEXT,                          -- AES-256-GCM, base64(iv||ct)
    api_key_prefix      VARCHAR(32),                  -- vd "sk-proj...z456" để hiển thị
    timeout_ms          INTEGER       NOT NULL DEFAULT 30000,
    temperature         NUMERIC(3,2)  NOT NULL DEFAULT 0.20,
    max_tokens          INTEGER,
    cache_enabled       BOOLEAN       NOT NULL DEFAULT TRUE,
    enabled             BOOLEAN       NOT NULL DEFAULT TRUE,
    is_active           BOOLEAN       NOT NULL DEFAULT FALSE,
    created_by          UUID          REFERENCES users(id),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at          TIMESTAMPTZ,

    CONSTRAINT chk_lpc_provider CHECK (
        provider IN ('openai','ollama','azure-openai','custom','openai-compatible')
    )
);

-- Chỉ 1 row active / environment (khi chưa xoá)
CREATE UNIQUE INDEX uq_lpc_active_per_env
    ON llm_provider_configs (environment_id)
    WHERE is_active = TRUE AND deleted_at IS NULL;

-- Tên gợi nhớ không trùng trong 1 env
CREATE UNIQUE INDEX uq_lpc_name_per_env
    ON llm_provider_configs (environment_id, LOWER(name))
    WHERE deleted_at IS NULL;

CREATE INDEX idx_lpc_env_enabled
    ON llm_provider_configs (environment_id, enabled)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_lpc_env_created
    ON llm_provider_configs (environment_id, created_at DESC)
    WHERE deleted_at IS NULL;

COMMENT ON TABLE llm_provider_configs IS
    'Cấu hình LLM provider — nhiều row/env, chọn 1 active. API key mã hoá at-rest.';

-- Gộp Policy, Redaction, Feature flags và LLM budget vào 1 bảng
-- để đọc 1 lần khi runtime. Được PolicyGate / Redactor / BudgetGuard
-- / FailureTriageWorker sử dụng thay @Value.

CREATE TABLE selfhealing_environment_configs (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id                UUID          NOT NULL UNIQUE REFERENCES environments(id),

    -- ── Auto-approval policy ──
    auto_approve_min_confidence   NUMERIC(4,3)  NOT NULL DEFAULT 0.800,
    auto_approve_max_blast_radius INTEGER       NOT NULL DEFAULT 5,
    max_attempts_per_failure      INTEGER       NOT NULL DEFAULT 3,
    verification_window_seconds   INTEGER       NOT NULL DEFAULT 120,
    allowed_actions               JSONB         NOT NULL DEFAULT '[]'::jsonb,

    -- ── Redaction ──
    redaction_enabled             BOOLEAN       NOT NULL DEFAULT TRUE,
    redaction_rules               JSONB         NOT NULL DEFAULT '[]'::jsonb,

    -- ── Feature flags ──
    selfhealing_enabled           BOOLEAN       NOT NULL DEFAULT TRUE,
    ai_enabled                    BOOLEAN       NOT NULL DEFAULT TRUE,

    -- ── LLM budget ──
    max_calls_per_minute          INTEGER       NOT NULL DEFAULT 20,
    max_calls_per_day             INTEGER       NOT NULL DEFAULT 1000,

    created_at                    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_sec_env ON selfhealing_environment_configs (environment_id);

COMMENT ON TABLE selfhealing_environment_configs IS
    'Cấu hình runtime (policy, redaction, flag, budget) — 1 row/environment.';
