-- process_definitions: platform-level metadata layered on top of Zeebe process
-- definitions (UC-01..UC-08, UC-12). created_by / archived_by reference the
-- users table created later in V9; omitted as foreign keys for the same
-- forward-reference reason documented in V2.
CREATE TABLE process_definitions (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id    UUID          NOT NULL REFERENCES environments(id),
    bpmn_process_id   VARCHAR(255)  NOT NULL,
    name              VARCHAR(255)  NOT NULL,
    description       TEXT,
    owner_team_id     UUID          REFERENCES teams(id),
    status            VARCHAR(50)   NOT NULL DEFAULT 'active',
    latest_version    INTEGER       NOT NULL DEFAULT 1,
    created_by        UUID,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    archived_at       TIMESTAMPTZ,
    archived_by       UUID,
    archived_reason   TEXT
);

-- Unique per environment + bpmn_process_id, but only while not archived,
-- so an archived key can be re-deployed as a brand new active definition.
CREATE UNIQUE INDEX uq_process_definitions_env_key
    ON process_definitions (environment_id, bpmn_process_id)
    WHERE archived_at IS NULL;

CREATE INDEX idx_process_definitions_owner_team ON process_definitions (owner_team_id);
CREATE INDEX idx_process_definitions_status ON process_definitions (status);

-- process_definition_versions: one row per successful Zeebe deployment (UC-04, UC-09).
-- Mở file V4__process_definitions.sql, sửa bảng process_definition_versions:
CREATE TABLE process_definition_versions (
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_definition_id           UUID          NOT NULL REFERENCES process_definitions(id),
    version_number                  INTEGER       NOT NULL,
    zeebe_deployment_key            BIGINT        NOT NULL,
    zeebe_process_definition_key    BIGINT        NOT NULL,
    bpmn_content                    TEXT          NOT NULL,
    bpmn_hash                       VARCHAR(64)   NOT NULL,
    deploy_source                   VARCHAR(50)   NOT NULL,
    migration_policy                VARCHAR(50),
    deployed_by                     UUID,
    deployed_at                     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    change_summary                  TEXT,
    created_at                      TIMESTAMPTZ   NOT NULL DEFAULT now(), -- <-- BỔ SUNG
    updated_at                      TIMESTAMPTZ   NOT NULL DEFAULT now(), -- <-- BỔ SUNG

    CONSTRAINT uq_pdv_definition_version UNIQUE (process_definition_id, version_number),
    CONSTRAINT uq_pdv_zeebe_definition_key UNIQUE (zeebe_process_definition_key)
);

CREATE INDEX idx_pdv_process_definition ON process_definition_versions (process_definition_id);

-- process_tags: free-form classification tags (UC-12).
CREATE TABLE process_tags (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_definition_id   UUID          NOT NULL REFERENCES process_definitions(id),
    tag                     VARCHAR(100)  NOT NULL,
    created_by              UUID,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_process_tags_definition_tag UNIQUE (process_definition_id, tag)
);
