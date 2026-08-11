-- Tenant scope foundation for Admin identities.
-- Transitional migration: tenant_id remains nullable so existing accounts are not guessed or elevated.
ALTER TABLE admin_user
    ADD COLUMN tenant_id UUID;

ALTER TABLE admin_user
    ADD CONSTRAINT fk_admin_user_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id);

CREATE INDEX idx_admin_user_tenant ON admin_user (tenant_id);

COMMENT ON COLUMN admin_user.tenant_id IS
    'NULL for platform SUPER_ADMIN and legacy accounts awaiting explicit assignment; required by domain for new OPERATOR/AUDITOR accounts.';
