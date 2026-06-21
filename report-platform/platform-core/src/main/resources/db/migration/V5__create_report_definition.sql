-- V5: report_definition
-- LÆ°u Ã½: report_definition.current_active_version_id tham chiáº¿u report_definition_version,
-- nhÆ°ng report_definition_version láº¡i tham chiáº¿u ngÆ°á»£c vá» report_definition (circular reference).
-- Giáº£i phÃ¡p: táº¡o cá»™t current_active_version_id táº¡i Ä‘Ã¢y KHÃ”NG kÃ¨m FK,
-- FK constraint Ä‘Æ°á»£c thÃªm á»Ÿ V6 (sau khi báº£ng report_definition_version Ä‘Ã£ tá»“n táº¡i).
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

COMMENT ON TABLE report_definition IS 'Äá»‹nh nghÄ©a report (owner tenant), cÃ³ thá»ƒ cÃ³ nhiá»u version';
COMMENT ON COLUMN report_definition.report_code IS 'Äá»‹nh danh business, unique trong pháº¡m vi tenant';
COMMENT ON COLUMN report_definition.current_active_version_id IS 'Trá» tá»›i version ACTIVE má»›i nháº¥t; FK Ä‘Æ°á»£c thÃªm á»Ÿ V6 do tham chiáº¿u vÃ²ng';