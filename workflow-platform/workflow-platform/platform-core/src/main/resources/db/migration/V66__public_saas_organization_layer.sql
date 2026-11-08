-- 1.1 organizations: top-level tenant
CREATE TABLE organizations (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(64)  NOT NULL,
    owner_user_id   UUID         NOT NULL REFERENCES users(id),
    plan            VARCHAR(32)  NOT NULL DEFAULT 'free',
    status          VARCHAR(32)  NOT NULL DEFAULT 'active',
    settings        JSONB        NOT NULL DEFAULT '{}'::jsonb,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT chk_organizations_plan
        CHECK (plan IN ('free', 'pro', 'enterprise')),
    CONSTRAINT chk_organizations_status
        CHECK (status IN ('active', 'suspended', 'deleted'))
);

-- Slug unique trong phạm vi active (cho phép tái sử dụng slug
-- của org đã soft-delete trong tương lai).
CREATE UNIQUE INDEX uq_organizations_slug_lower
    ON organizations (LOWER(slug))
    WHERE deleted_at IS NULL;

CREATE INDEX idx_organizations_owner
    ON organizations (owner_user_id)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_organizations_status
    ON organizations (status)
    WHERE deleted_at IS NULL;

COMMENT ON TABLE organizations IS
    'Top-level tenant. Personal workspace = 1 member; team workspace = N members.';
COMMENT ON COLUMN organizations.owner_user_id IS
    'Bootstrap owner. Đảm bảo có ít nhất 1 owner active qua MemberRolePolicy ở app.';

-- 1.2 organization_members: source of truth cho role owner/member
CREATE TABLE organization_members (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id  UUID         NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id          UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role             VARCHAR(16)  NOT NULL,
    status           VARCHAR(16)  NOT NULL DEFAULT 'active',
    invited_by       UUID         REFERENCES users(id),
    invited_at       TIMESTAMPTZ,
    joined_at        TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_organization_members
        UNIQUE (organization_id, user_id),
    CONSTRAINT chk_organization_members_role
        CHECK (role IN ('owner', 'member')),
    CONSTRAINT chk_organization_members_status
        CHECK (status IN ('active', 'invited', 'removed'))
);

CREATE INDEX idx_organization_members_org_active
    ON organization_members (organization_id)
    WHERE status = 'active';

CREATE INDEX idx_organization_members_user_active
    ON organization_members (user_id)
    WHERE status = 'active';

COMMENT ON TABLE organization_members IS
    'Nguồn sự thật của role owner/member. Tách hoàn toàn khỏi user_roles.';

-- 1.3 organization_invitations: pending invite tokens
CREATE TABLE organization_invitations (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id  UUID         NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email            VARCHAR(255) NOT NULL,
    role             VARCHAR(16)  NOT NULL,
    token_hash       VARCHAR(64)  NOT NULL,
    invited_by       UUID         NOT NULL REFERENCES users(id),
    expires_at       TIMESTAMPTZ  NOT NULL,
    accepted_at      TIMESTAMPTZ,
    revoked_at       TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_organization_invitations_token
        UNIQUE (token_hash),
    CONSTRAINT chk_organization_invitations_role
        CHECK (role IN ('owner', 'member'))
);

-- Chỉ 1 invitation PENDING / (org, email)
CREATE UNIQUE INDEX uq_organization_invitations_pending
    ON organization_invitations (organization_id, LOWER(email))
    WHERE accepted_at IS NULL AND revoked_at IS NULL;

CREATE INDEX idx_organization_invitations_org
    ON organization_invitations (organization_id, created_at DESC);

CREATE INDEX idx_organization_invitations_email
    ON organization_invitations (LOWER(email))
    WHERE accepted_at IS NULL AND revoked_at IS NULL;

CREATE INDEX idx_organization_invitations_expiry
    ON organization_invitations (expires_at)
    WHERE accepted_at IS NULL AND revoked_at IS NULL;

COMMENT ON TABLE organization_invitations IS
    'Single-use tokens. token_hash = SHA-256(raw), không bao giờ lưu raw.';

-- 1.4 email_verification_tokens: public signup verification
CREATE TABLE email_verification_tokens (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64)  NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_email_verification_tokens_token
        UNIQUE (token_hash)
);

CREATE INDEX idx_email_verification_tokens_user
    ON email_verification_tokens (user_id)
    WHERE used_at IS NULL;

CREATE INDEX idx_email_verification_tokens_expiry
    ON email_verification_tokens (expires_at)
    WHERE used_at IS NULL;

COMMENT ON TABLE email_verification_tokens IS
    'Xác minh email khi signup. TTL 24h. Nhiều row/user cho phép resend.';

-- ============================================================
-- 2. ALTER EXISTING TABLES
-- ============================================================

-- 2.1 environments
ALTER TABLE environments
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id),
    ADD COLUMN IF NOT EXISTS is_default BOOLEAN NOT NULL DEFAULT false;

-- Mỗi org tối đa 1 default env
CREATE UNIQUE INDEX uq_environments_default_per_org
    ON environments (organization_id)
    WHERE is_default = true AND organization_id IS NOT NULL;

CREATE INDEX idx_environments_org
    ON environments (organization_id);

COMMENT ON COLUMN environments.organization_id IS
    'Nullable trong upgrade window; V67 sẽ set NOT NULL sau khi app code update.';
COMMENT ON COLUMN environments.is_default IS
    'Env mặc định của org. Personal workspace auto-provision 1 env.';

-- 2.2 users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS email_verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS default_organization_id UUID REFERENCES organizations(id);

CREATE INDEX idx_users_default_org
    ON users (default_organization_id)
    WHERE default_organization_id IS NOT NULL;

COMMENT ON COLUMN users.email_verified_at IS
    'NULL = chưa xác minh. Public signup bắt buộc verify trước khi login.';
COMMENT ON COLUMN users.default_organization_id IS
    'Org mặc định khi login. Cho phép multi-org sau này.';

-- 2.3 teams
ALTER TABLE teams
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id);

CREATE INDEX idx_teams_org
    ON teams (organization_id)
    WHERE deleted_at IS NULL;

COMMENT ON COLUMN teams.organization_id IS
    'Nullable trong upgrade window; V67 sẽ set NOT NULL.';

-- 2.4 audit_logs
ALTER TABLE audit_logs
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id);

CREATE INDEX idx_audit_logs_org_created
    ON audit_logs (organization_id, created_at DESC)
    WHERE organization_id IS NOT NULL;

COMMENT ON COLUMN audit_logs.organization_id IS
    'Denormalize từ environment cho billing/compliance per-org.';

-- 2.5 refresh_token_sessions
ALTER TABLE refresh_token_sessions
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id);

CREATE INDEX idx_refresh_token_sessions_org
    ON refresh_token_sessions (organization_id)
    WHERE revoked_at IS NULL;

COMMENT ON COLUMN refresh_token_sessions.organization_id IS
    'Session thuộc 1 org. Switch org = session mới.';

-- 2.6 user_roles — KHÔNG đổi schema, chỉ thêm comment để rõ ngữ nghĩa mới
COMMENT ON COLUMN user_roles.role_name IS
    'Global roles: platform_admin, process_owner, operator, viewer. '
    'Org-scoped roles (owner/member) sống ở organization_members.role.';

-- ============================================================
-- 3. DATA BACKFILL — "internal" org cho installations hiện có
-- ============================================================
-- Fresh DB (0 user): toàn bộ block này là no-op.
-- Upgrade (có user): mọi dữ liệu được gán về 1 org "internal".

DO $$
DECLARE
    v_user_count INT;
    v_owner_id   UUID;
    v_org_id     UUID := '00000000-0000-0000-0000-000000000001';
BEGIN
    SELECT COUNT(*) INTO v_user_count FROM users;

    IF v_user_count = 0 THEN
        RAISE NOTICE 'V66: fresh database — skipping internal org backfill';
    ELSE
        -- Ưu tiên platform_admin, nếu không có thì user cũ nhất
        SELECT u.id INTO v_owner_id
        FROM users u
        WHERE EXISTS (
            SELECT 1 FROM user_roles r
            WHERE r.user_id = u.id AND r.role_name = 'platform_admin'
        )
        ORDER BY u.created_at ASC
        LIMIT 1;

        IF v_owner_id IS NULL THEN
            SELECT id INTO v_owner_id FROM users ORDER BY created_at ASC LIMIT 1;
        END IF;

        -- 3.1 Tạo internal org (idempotent theo PK)
        INSERT INTO organizations (id, name, slug, owner_user_id, plan, status)
        VALUES (v_org_id, 'Internal', 'internal', v_owner_id, 'enterprise', 'active')
        ON CONFLICT (id) DO NOTHING;

        -- 3.2 Gán mọi env chưa có org
        UPDATE environments
        SET organization_id = v_org_id
        WHERE organization_id IS NULL;

        -- 3.3 Đảm bảo có ít nhất 1 default env
        IF NOT EXISTS (SELECT 1 FROM environments WHERE is_default = true) THEN
            WITH oldest AS (
                SELECT id FROM environments ORDER BY created_at ASC LIMIT 1
            )
            UPDATE environments e
            SET is_default = true
            FROM oldest
            WHERE e.id = oldest.id;
        END IF;

        -- 3.4 Gán mọi team chưa có org
        UPDATE teams
        SET organization_id = v_org_id
        WHERE organization_id IS NULL;

        -- 3.5 Denormalize org vào audit_logs qua env
        UPDATE audit_logs a
        SET organization_id = v_org_id
        WHERE a.organization_id IS NULL
          AND (
              a.environment_id IS NULL
              OR a.environment_id IN (
                  SELECT id FROM environments WHERE organization_id = v_org_id
              )
          );

        -- 3.6 Pin các session cũ vào internal org
        UPDATE refresh_token_sessions
        SET organization_id = v_org_id
        WHERE organization_id IS NULL;

        -- 3.7 Mọi user cũ trở thành member của internal
        --     (platform_admin → owner, còn lại → member)
        INSERT INTO organization_members
            (id, organization_id, user_id, role, status, joined_at)
        SELECT
            gen_random_uuid(),
            v_org_id,
            u.id,
            CASE
                WHEN EXISTS (
                    SELECT 1 FROM user_roles r
                    WHERE r.user_id = u.id AND r.role_name = 'platform_admin'
                ) THEN 'owner'
                ELSE 'member'
            END,
            'active',
            u.created_at
        FROM users u
        ON CONFLICT (organization_id, user_id) DO NOTHING;

        -- 3.8 Set default org cho mọi user cũ
        UPDATE users
        SET default_organization_id = v_org_id
        WHERE default_organization_id IS NULL;

        RAISE NOTICE
            'V66: internal org backfill complete (owner=%, users=%)',
            v_owner_id, v_user_count;
    END IF;
END $$;

-- ============================================================
-- 4. DEFERRED — KHÔNG chạy trong V66
-- ============================================================
-- Các cột sau cố tình để NULLABLE, sẽ set NOT NULL trong V67
-- sau khi app code được cập nhật để luôn truyền organization_id:
--
--   environments.organization_id
--   teams.organization_id
--   audit_logs.organization_id         (optional — có thể giữ NULL cho system events)
--   refresh_token_sessions.organization_id
--
-- organizations.owner_user_id đã NOT NULL vì:
--   - Bảng mới, không có row cũ khi upgrade
--   - Fresh DB: bảng rỗng → constraint luôn thỏa
--   - Chỉ OrganizationProvisioningService ghi org (sẽ tạo trong phase 2)
-- ============================================================