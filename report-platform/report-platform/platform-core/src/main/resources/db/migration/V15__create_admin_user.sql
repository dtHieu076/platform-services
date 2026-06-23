-- V15: admin_user (tá»‘i giáº£n, phá»¥c vá»¥ Admin UI)
CREATE TABLE admin_user (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username      VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_admin_user_username UNIQUE (username),
    CONSTRAINT ck_admin_user_role CHECK (role IN ('SUPER_ADMIN', 'OPERATOR')),
    CONSTRAINT ck_admin_user_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

COMMENT ON TABLE admin_user IS 'Tá»‘i giáº£n, phá»¥c vá»¥ Admin UI. Náº¿u tÃ­ch há»£p SSO/IdP ná»™i bá»™, báº£ng nÃ y cÃ³ thá»ƒ thay báº±ng external identity reference';

-- ÄÃ³ng cÃ¡c FK trÃ¬ hoÃ£n tá»« V7 (report_share_permission.created_by) vÃ  V12 (dead_letter_record.resolved_by_admin_id)
ALTER TABLE report_share_permission
    ADD CONSTRAINT fk_rsp_created_by_admin
        FOREIGN KEY (created_by) REFERENCES admin_user (id);

ALTER TABLE dead_letter_record
    ADD CONSTRAINT fk_dlr_resolved_by_admin
        FOREIGN KEY (resolved_by_admin_id) REFERENCES admin_user (id);