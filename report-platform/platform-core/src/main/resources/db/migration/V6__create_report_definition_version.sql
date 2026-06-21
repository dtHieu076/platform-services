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

COMMENT ON TABLE report_definition_version IS 'Lá»‹ch sá»­ version cá»§a 1 report_definition (schema/template thay Ä‘á»•i theo thá»i gian)';
COMMENT ON COLUMN report_definition_version.version_number IS 'Dáº¡ng MAJOR.MINOR, vÃ­ dá»¥ 1.3';
COMMENT ON COLUMN report_definition_version.schema_json IS 'Khai bÃ¡o field/param: [{name, type, required, deprecatedSinceVersion}]';
COMMENT ON COLUMN report_definition_version.channel_default IS 'NULL = Ä‘á»ƒ AUTO tá»± quyáº¿t theo 5 tÃ­n hiá»‡u';
COMMENT ON COLUMN report_definition_version.provider_registration_id IS 'NULL náº¿u data chá»‰ qua push khÃ´ng cá»‘ Ä‘á»‹nh 1 provider';
COMMENT ON COLUMN report_definition_version.result_ttl_seconds IS 'Override TTL káº¿t quáº£; NULL = dÃ¹ng default toÃ n cá»¥c';
COMMENT ON COLUMN report_definition_version.published_at IS 'Thá»i Ä‘iá»ƒm chuyá»ƒn ACTIVE';

-- ÄÃ³ng tham chiáº¿u vÃ²ng: thÃªm FK report_definition.current_active_version_id -> report_definition_version.id
ALTER TABLE report_definition
    ADD CONSTRAINT fk_report_definition_current_active_version
        FOREIGN KEY (current_active_version_id) REFERENCES report_definition_version (id);

-- V_xx__add_template_complexity_and_sub_report_count.sql
ALTER TABLE report_definition_version
    ADD COLUMN template_complexity VARCHAR(8),
    ADD COLUMN sub_report_count INT NOT NULL DEFAULT 0;