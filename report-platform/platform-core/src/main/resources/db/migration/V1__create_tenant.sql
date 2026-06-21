-- V1: tenant
CREATE TABLE tenant (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_code  VARCHAR(64)  NOT NULL,
    name         VARCHAR(255) NOT NULL,
    description  TEXT,
    status       VARCHAR(16)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_tenant_tenant_code UNIQUE (tenant_code),
    CONSTRAINT ck_tenant_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DEACTIVATED'))
);

COMMENT ON TABLE tenant IS 'Tenant gá»‘c cá»§a há»‡ thá»‘ng, cÃ³ thá»ƒ vá»«a lÃ  Provider vá»«a lÃ  Consumer';