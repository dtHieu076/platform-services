-- system_configs: infrastructure / engine / security / communication settings
-- managed exclusively through the AdminUI (UC-41, UC-42, UC-43).
-- Note: updated_by references the users table, created later in V9. The
-- foreign key is intentionally omitted here and NOT retro-added, since
-- system configuration may be seeded before any user account exists;
-- referential integrity for this column is enforced at the application layer.
CREATE TABLE system_configs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id  UUID          REFERENCES environments(id),
    config_group    VARCHAR(100)  NOT NULL,
    config_key      VARCHAR(255)  NOT NULL,
    config_value    TEXT          NOT NULL,
    is_secret       BOOLEAN       NOT NULL DEFAULT false,
    version         INTEGER       NOT NULL DEFAULT 1,
    previous_value  TEXT,
    updated_by      UUID,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_system_configs_group_key UNIQUE (environment_id, config_group, config_key)
);

CREATE INDEX idx_system_configs_environment ON system_configs (environment_id);
