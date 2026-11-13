-- V74: Mở rộng trigger VALIDATE_WARNING + partial unique index chống TOCTOU
-- cho error/warning intake.
--
-- 1. Constraint trigger thêm giá trị VALIDATE_WARNING (warning tách khỏi
--    VALIDATE_FAILED — xem BpmnReviewTrigger#VALIDATE_WARNING).
-- 2. Partial unique index để bắt race trong dedup: 2 request song song cùng
--    (env, hash, trigger) có thể cùng thấy "chưa có review" ở bước check
--    application-level rồi cùng insert. Index là safety net, không thay thế
--    check ở application (check giữ fast path + dedup theo time-window).

-- ── 1. Trigger constraint ──
ALTER TABLE bpmn_reviews DROP CONSTRAINT IF EXISTS chk_bpmn_reviews_trigger;

ALTER TABLE bpmn_reviews
    ADD CONSTRAINT chk_bpmn_reviews_trigger
    CHECK (trigger IN (
        'AUTO_DEPLOY',
        'MANUAL',
        'VALIDATE_FAILED',
        'DEPLOY_FAILED',
        'SYNTAX_ERROR',
        'VALIDATE_WARNING'
    ));

COMMENT ON COLUMN bpmn_reviews.trigger IS
    'AUTO_DEPLOY: detector phát hiện version mới. MANUAL: user gọi API. '
    'VALIDATE_FAILED/DEPLOY_FAILED/SYNTAX_ERROR: error intake. '
    'VALIDATE_WARNING: warning intake (tách khỏi VALIDATE_FAILED để dedup không chồng lấn).';

-- ── 2. Partial unique index cho error/warning intake ──
-- Dọn dẹp duplicate in-flight trước khi tạo index (production có thể đã có
-- duplicate do dedup TOCTOU). Giữ cái oldest, fail cái còn lại — không xoá để
-- bảo toàn audit trail.
WITH ranked AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY environment_id, raw_bpmn_hash, trigger
               ORDER BY created_at ASC
           ) AS rn
    FROM bpmn_reviews
    WHERE completed_at IS NULL
      AND raw_bpmn_hash IS NOT NULL
)
UPDATE bpmn_reviews r
SET status        = 'FAILED',
    error_message = 'V74 migration: duplicate in-flight review',
    completed_at  = now(),
    updated_at    = now()
FROM ranked
WHERE r.id = ranked.id
  AND ranked.rn > 1;

CREATE UNIQUE INDEX uq_bpmn_reviews_error_intake_inflight
    ON bpmn_reviews (environment_id, raw_bpmn_hash, trigger)
    WHERE completed_at IS NULL
      AND raw_bpmn_hash IS NOT NULL;

COMMENT ON INDEX uq_bpmn_reviews_error_intake_inflight IS
    'Safety net dedup cho error/warning intake. Version-bound review (raw_bpmn_hash IS NULL) '
    'đã được bảo vệ bởi uq_bpmn_reviews_active_version. '
    'COMPLETED/FAILED không bị chặn — cho phép retry sau khi admin fix config.';