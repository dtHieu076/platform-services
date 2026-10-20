-- Bảng map (process_definition_version, element) → webhook endpoint
-- Ghi nhận webhook nào trigger message catch event nào trong từng version.

CREATE TABLE process_message_event_references (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    process_definition_id UUID NOT NULL,
    process_definition_version_id UUID NOT NULL,
    webhook_endpoint_id UUID NOT NULL,

    element_id VARCHAR(255) NOT NULL,
    element_name VARCHAR(255),
    message_name VARCHAR(255) NOT NULL,
    correlation_key_expr VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_pmer_definition
        FOREIGN KEY (process_definition_id)
        REFERENCES process_definitions(id) ON DELETE CASCADE,

    CONSTRAINT fk_pmer_version
        FOREIGN KEY (process_definition_version_id)
        REFERENCES process_definition_versions(id) ON DELETE CASCADE,

    CONSTRAINT fk_pmer_webhook
        FOREIGN KEY (webhook_endpoint_id)
        REFERENCES webhook_endpoints(id),

    CONSTRAINT uq_pmer_version_element
        UNIQUE (process_definition_version_id, element_id)
);

CREATE INDEX idx_pmer_definition
    ON process_message_event_references (process_definition_id);

CREATE INDEX idx_pmer_version
    ON process_message_event_references (process_definition_version_id);

CREATE INDEX idx_pmer_webhook
    ON process_message_event_references (webhook_endpoint_id);

CREATE INDEX idx_pmer_message_name
    ON process_message_event_references (process_definition_id, message_name);

COMMENT ON TABLE process_message_event_references IS
    'Map BPMN message event → inbound webhook endpoint trigger. Immutable per version.';