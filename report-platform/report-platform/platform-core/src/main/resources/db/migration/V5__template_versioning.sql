-- =============================================================================
-- V5__template_versioning.sql  (EP-002 · US-007)
--   Nâng report_template thành mô hình versioned:
--     (1) Tạo bảng report_template_version.
--     (2) Backfill: mỗi template hiện có -> 1 version (v1, PUBLISHED) từ checksum/storage_key cũ.
--     (3) Chuyển FK của report_template_parameter: template_id -> template_version_id.
--     (4) Gỡ cột content khỏi report_template (checksum, storage_key).
--   Bất biến "tối đa 1 PUBLISHED / template" enforce bằng partial unique index.
--   Chạy sau V4__admin_lockout.
-- =============================================================================

-- (1) Bảng version -----------------------------------------------------------
CREATE TABLE report_template_version (
    id               UUID          PRIMARY KEY,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    template_id      UUID          NOT NULL,
    version_number   INTEGER       NOT NULL,
    status           VARCHAR(16)   NOT NULL,           -- DRAFT / PUBLISHED / ARCHIVED
    checksum         VARCHAR(64)   NOT NULL,
    storage_key      VARCHAR(1024) NOT NULL,
    complexity       VARCHAR(16),                       -- LOW/MEDIUM/HIGH, null tới khi publish (US-009)
    sub_report_count INTEGER       NOT NULL DEFAULT 0,
    CONSTRAINT uk_tplver_template_number UNIQUE (template_id, version_number),
    CONSTRAINT fk_tplver_template FOREIGN KEY (template_id)
        REFERENCES report_template (id) ON DELETE CASCADE
);
CREATE INDEX idx_tplver_template ON report_template_version (template_id);
CREATE INDEX idx_tplver_checksum ON report_template_version (checksum);
-- Bất biến: tối đa 1 PUBLISHED cho mỗi template.
CREATE UNIQUE INDEX uk_tplver_one_published
    ON report_template_version (template_id) WHERE status = 'PUBLISHED';

-- (2) Backfill từ dữ liệu template hiện có ------------------------------------
INSERT INTO report_template_version
    (id, created_at, updated_at, template_id, version_number, status, checksum, storage_key, sub_report_count)
SELECT gen_random_uuid(), created_at, updated_at, id, 1, 'PUBLISHED', checksum, storage_key, 0
  FROM report_template;

-- (3) Repoint parameters: template_id -> template_version_id -------------------
ALTER TABLE report_template_parameter ADD COLUMN template_version_id UUID;

UPDATE report_template_parameter p
   SET template_version_id = v.id
  FROM report_template_version v
 WHERE v.template_id = p.template_id;

ALTER TABLE report_template_parameter ALTER COLUMN template_version_id SET NOT NULL;
ALTER TABLE report_template_parameter DROP CONSTRAINT IF EXISTS fk_template_param_template;
ALTER TABLE report_template_parameter
    ADD CONSTRAINT fk_tplparam_version FOREIGN KEY (template_version_id)
        REFERENCES report_template_version (id) ON DELETE CASCADE;
DROP INDEX IF EXISTS idx_template_param_template;
CREATE INDEX idx_tplparam_version ON report_template_parameter (template_version_id);
ALTER TABLE report_template_parameter DROP COLUMN template_id;

-- (4) Gỡ cột content khỏi report_template -------------------------------------
DROP INDEX IF EXISTS idx_template_checksum;
ALTER TABLE report_template DROP COLUMN checksum;
ALTER TABLE report_template DROP COLUMN storage_key;
