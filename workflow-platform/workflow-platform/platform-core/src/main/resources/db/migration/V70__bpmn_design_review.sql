-- V70: BPMN Design Review (Agent A1)
--
-- Feature: tự động review mỗi BPMN version khi deploy, phát hiện anti-pattern
-- bằng rule engine (deterministic), enrich bằng LLM (business impact + patch
-- cụ thể + priority), user accept/dismiss từng finding.
--
-- Design notes:
--   - 1 active review/version qua partial unique index trên completed_at IS NULL.
--     Sau COMPLETED/FAILED, cho phép re-review — tạo row mới (audit trail immutable).
--   - Finding lifecycle: OPEN → ACCEPTED / DISMISSED. Terminal, không revert.
--     Muốn thay đổi quyết định → trigger review mới.
--   - suggested_patch do rule sinh ra (deterministic, an toàn). LLM chỉ enrich
--     explanation, không tự sinh XML snippet.
--   - Không FK tới users(id) cho reviewed_by — giữ pattern selfhealing V59/V64:
--     audit trail không bị ảnh hưởng bởi user deletion.

CREATE TABLE bpmn_reviews (
    id                            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id                UUID NOT NULL REFERENCES environments(id),
    process_definition_id         UUID NOT NULL REFERENCES process_definitions(id),
    process_definition_version_id UUID NOT NULL REFERENCES process_definition_versions(id),
    version_number                INTEGER NOT NULL,
    status                        VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    trigger                       VARCHAR(16) NOT NULL DEFAULT 'AUTO_DEPLOY',
    summary                       TEXT,
    error_message                 TEXT,
    provider_snapshot_id          UUID,
    provider_snapshot             VARCHAR(64),
    model_snapshot                VARCHAR(128),
    tokens_prompt                 BIGINT NOT NULL DEFAULT 0,
    tokens_completion             BIGINT NOT NULL DEFAULT 0,
    created_at                    TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at                    TIMESTAMPTZ,
    completed_at                  TIMESTAMPTZ,
    updated_at                    TIMESTAMPTZ NOT NULL DEFAULT now(),
    version                       BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_bpmn_reviews_status
        CHECK (status IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED')),
    CONSTRAINT chk_bpmn_reviews_trigger
        CHECK (trigger IN ('AUTO_DEPLOY', 'MANUAL'))
);

-- Tối đa 1 active review/version. completed_at set = terminal = không chặn re-review.
-- Cover: race giữa detector và manual trigger (cùng insert PENDING cho 1 version).
CREATE UNIQUE INDEX uq_bpmn_reviews_active_version
    ON bpmn_reviews (process_definition_version_id)
    WHERE completed_at IS NULL;

-- Scheduler claim: WHERE status = 'PENDING' ORDER BY created_at ASC
CREATE INDEX ix_bpmn_reviews_claim
    ON bpmn_reviews (status, created_at)
    WHERE status = 'PENDING';

-- UI: list reviews của 1 version (kể cả lịch sử re-review)
CREATE INDEX ix_bpmn_reviews_version
    ON bpmn_reviews (process_definition_version_id, created_at DESC);

-- UI + analytics: reviews của 1 definition xuyên các version
CREATE INDEX ix_bpmn_reviews_definition
    ON bpmn_reviews (process_definition_id, created_at DESC);

-- Analytics: reviews theo env (acceptance rate, % review auto vs manual)
CREATE INDEX ix_bpmn_reviews_env
    ON bpmn_reviews (environment_id, created_at DESC);

COMMENT ON TABLE bpmn_reviews IS
    'Review BPMN per version. Tối đa 1 active/version; re-review tạo row mới.';
COMMENT ON COLUMN bpmn_reviews.trigger IS
    'AUTO_DEPLOY: detector phát hiện version mới. MANUAL: user gọi API.';
COMMENT ON COLUMN bpmn_reviews.completed_at IS
    'Set khi COMPLETED hoặc FAILED. NULL = active (PENDING/RUNNING).';
COMMENT ON COLUMN bpmn_reviews.version IS
    'JPA @Version cho optimistic locking — chặn 2 runner claim cùng 1 review.';


CREATE TABLE bpmn_findings (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id       UUID NOT NULL REFERENCES bpmn_reviews(id) ON DELETE CASCADE,
    rule_id         VARCHAR(64) NOT NULL,
    severity        VARCHAR(16) NOT NULL,
    element_id      VARCHAR(255),
    element_name    VARCHAR(255),
    title           TEXT NOT NULL,
    impact          TEXT,
    suggested_patch TEXT,
    confidence      DOUBLE PRECISION,
    priority        INTEGER NOT NULL DEFAULT 99,
    review_status   VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    reviewed_by     UUID,
    reviewed_at     TIMESTAMPTZ,
    review_note     TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT chk_bpmn_findings_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_bpmn_findings_review_status
        CHECK (review_status IN ('OPEN', 'ACCEPTED', 'DISMISSED')),
    CONSTRAINT chk_bpmn_findings_priority
        CHECK (priority >= 1)
);

-- UI: list findings của 1 review, sort priority (1 = quan trọng nhất)
CREATE INDEX ix_bpmn_findings_review
    ON bpmn_findings (review_id, priority, created_at);

-- Analytics: acceptance rate (GROUP BY review_status cho 1 tập review_id)
CREATE INDEX ix_bpmn_findings_review_status
    ON bpmn_findings (review_id, review_status);

COMMENT ON TABLE bpmn_findings IS
    'Anti-pattern detection. review_status OPEN → ACCEPTED/DISMISSED (terminal).';
COMMENT ON COLUMN bpmn_findings.rule_id IS
    'Stable ID của rule, vd MESSAGE_EVENT_NO_CORRELATION. Dùng để match LLM output '
    '(findings có ruleId không khớp detection → skip, chống LLM fabricate elementId).';
COMMENT ON COLUMN bpmn_findings.suggested_patch IS
    'XML/design patch do rule sinh ra (deterministic). LLM không tự sinh patch.';
COMMENT ON COLUMN bpmn_findings.review_status IS
    'OPEN: chưa quyết định. ACCEPTED/DISMISSED: đã quyết định (không revert).';