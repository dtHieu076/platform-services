-- V7: report_share_permission
CREATE TABLE report_share_permission (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_tenant_id  UUID         NOT NULL,
    target_tenant_id UUID         NOT NULL,
    report_code      VARCHAR(128) NOT NULL,
    expires_at       TIMESTAMPTZ,
    created_by       UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_rsp_owner_tenant
        FOREIGN KEY (owner_tenant_id) REFERENCES tenant (id),
    CONSTRAINT fk_rsp_target_tenant
        FOREIGN KEY (target_tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_rsp_owner_target_report_code UNIQUE (owner_tenant_id, target_tenant_id, report_code)
);

CREATE INDEX idx_rsp_target_tenant_id ON report_share_permission (target_tenant_id);

COMMENT ON TABLE report_share_permission IS 'Chia sáº» report_definition cá»§a owner_tenant cho target_tenant';
COMMENT ON COLUMN report_share_permission.expires_at IS 'NULL = vÃ´ háº¡n';
COMMENT ON COLUMN report_share_permission.created_by IS 'FK -> admin user (náº¿u cÃ³ báº£ng quáº£n trá»‹ viÃªn riÃªng); FK chÃ­nh thá»©c Ä‘Æ°á»£c thÃªm á»Ÿ V15';