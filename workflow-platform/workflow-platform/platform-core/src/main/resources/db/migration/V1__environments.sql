-- Enables gen_random_uuid() used as the default value for every UUID primary key
-- across the schema (see 03-database-spec-v2.md section 1: "UUID lam primary key").
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- environments: isolates data between dev / staging / production (UC-44).
CREATE TABLE environments (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(100)  NOT NULL,
    display_name   VARCHAR(255)  NOT NULL,
    description    TEXT,
    is_production  BOOLEAN       NOT NULL DEFAULT false,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_environments_name UNIQUE (name)
);
