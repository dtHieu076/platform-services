-- Lưu quan hệ giữa từng phiên bản quy trình,
-- Service Task trong BPMN và Topic tương ứng.
--
-- Mỗi Service Task thuộc một phiên bản quy trình
-- chỉ có một Topic được tham chiếu.

CREATE TABLE process_topic_references (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    process_definition_id UUID NOT NULL,
    process_definition_version_id UUID NOT NULL,
    topic_id UUID NOT NULL,

    element_id VARCHAR(255) NOT NULL,
    element_name VARCHAR(255),

    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_ptr_process_definition
        FOREIGN KEY (process_definition_id)
        REFERENCES process_definitions(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_ptr_process_definition_version
        FOREIGN KEY (process_definition_version_id)
        REFERENCES process_definition_versions(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_ptr_topic
        FOREIGN KEY (topic_id)
        REFERENCES topics(id),

    CONSTRAINT uq_ptr_version_element
        UNIQUE (
            process_definition_version_id,
            element_id
        )
);

CREATE INDEX idx_ptr_process_definition
    ON process_topic_references (
        process_definition_id
    );

CREATE INDEX idx_ptr_process_definition_version
    ON process_topic_references (
        process_definition_version_id
    );

CREATE INDEX idx_ptr_topic
    ON process_topic_references (
        topic_id
    );