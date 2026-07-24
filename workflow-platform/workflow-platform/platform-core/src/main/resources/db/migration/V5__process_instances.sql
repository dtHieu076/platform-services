-- process_instances: shadow record synced from Zeebe via the Sync Consumer
-- (Exporter -> Kafka -> Sync Consumer, see ARCHITECTURE.md section 4).
-- started_by_service_id references services, created later in V8; omitted
-- as a foreign key here for the same forward-reference reason as V2.
CREATE TABLE process_instances (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id                UUID          NOT NULL REFERENCES environments(id),
    zeebe_process_instance_key    BIGINT        NOT NULL,
    process_definition_id         UUID          NOT NULL REFERENCES process_definitions(id),
    process_version               INTEGER       NOT NULL,
    status                        VARCHAR(50)   NOT NULL,
    started_by_type               VARCHAR(50)   NOT NULL,
    started_by_user_id            UUID,
    started_by_service_id         UUID,
    started_by_external_key       VARCHAR(255),
    business_key                  VARCHAR(255),
    initial_variables              JSONB,
    start_time                    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    end_time                      TIMESTAMPTZ,
    terminate_reason               TEXT,
    terminated_by                 UUID,
    created_at                    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at                    TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_process_instances_zeebe_key UNIQUE (zeebe_process_instance_key)
);

CREATE INDEX idx_process_instances_env_status ON process_instances (environment_id, status);
CREATE INDEX idx_process_instances_definition_status ON process_instances (process_definition_id, status);
CREATE INDEX idx_process_instances_business_key ON process_instances (business_key);
CREATE INDEX idx_process_instances_started_by_service ON process_instances (started_by_service_id);

-- process_instance_elements: full activation history of every BPMN element
-- instance, replacing the Camunda 7 activity-instance query API.
CREATE TABLE process_instance_elements (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id      UUID          NOT NULL REFERENCES process_instances(id),
    element_instance_key     BIGINT        NOT NULL,
    element_id               VARCHAR(255)  NOT NULL,
    element_name             VARCHAR(255),
    element_type             VARCHAR(100)  NOT NULL,
    state                    VARCHAR(50)   NOT NULL,
    entered_at               TIMESTAMPTZ   NOT NULL,
    exited_at                TIMESTAMPTZ,
    assignee_service_id      UUID,

    CONSTRAINT uq_pie_element_instance_key UNIQUE (element_instance_key)
);

CREATE INDEX idx_pie_instance_state ON process_instance_elements (process_instance_id, state);
CREATE INDEX idx_pie_instance_entered ON process_instance_elements (process_instance_id, entered_at);

-- process_instance_variables: current-value snapshot maintained by the Sync
-- Consumer, replacing the Camunda 7 synchronous variables query API.
CREATE TABLE process_instance_variables (
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id             UUID          NOT NULL REFERENCES process_instances(id),
    variable_name                   VARCHAR(255)  NOT NULL,
    current_value                   JSONB         NOT NULL,
    scope_element_instance_key      BIGINT        NOT NULL,
    updated_at                      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_piv_instance_name_scope UNIQUE (process_instance_id, variable_name, scope_element_instance_key)
);

-- instance_token_moves: audit trail for manual token relocation (UC-22),
-- the highest-risk operational override in the platform.
CREATE TABLE instance_token_moves (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_instance_id           UUID          NOT NULL REFERENCES process_instances(id),
    from_element_instance_key     BIGINT        NOT NULL,
    from_element_id               VARCHAR(255)  NOT NULL,
    from_element_name             VARCHAR(255),
    to_element_id                 VARCHAR(255)  NOT NULL,
    to_element_name               VARCHAR(255),
    move_reason                   TEXT          NOT NULL,
    moved_by                      UUID          NOT NULL,
    moved_at                      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_itm_process_instance ON instance_token_moves (process_instance_id);
CREATE INDEX idx_itm_from_element_instance_key ON instance_token_moves (from_element_instance_key);
