-- V71: Performance Anomaly Watch (Agent A2)
--
-- Feature: agent giám sát hiệu năng theo lịch, phát hiện suy giảm element
-- qua đa tín hiệu (latency/throughput/retry/activation) và tương quan với
-- change events ở mức element/topic/worker. Chỉ sinh insight khi coherent
-- anomaly + correlation đủ mạnh + diagnosis không bị suppress.
--
-- Hai bảng:
--   1. performance_insight   — insight sinh ra từ watch cycle (idempotent qua dedup_key)
--   2. performance_ground_truth — label thủ công cho evaluation (precision/recall,
--                                  diagnosis accuracy, silence correctness)
--
-- Không FK tới users(id) cho labeled_by — theo pattern selfhealing V59/V64/V70:
-- audit trail không bị ảnh hưởng bởi user deletion.
-- FK tới environments(id) giữ nguyên như V70.

CREATE TABLE performance_insight (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id          UUID NOT NULL REFERENCES environments(id),
    provider_config_id      UUID,
    element_id              VARCHAR(255) NOT NULL,
    process_key             VARCHAR(255) NOT NULL,
    diagnosis_type          VARCHAR(32) NOT NULL,
    dedup_key               VARCHAR(64) NOT NULL,
    signal_breakdown        TEXT,
    topology_context        TEXT,
    narrative               TEXT,
    suggested_action_type   VARCHAR(64),
    suggested_action_detail TEXT,
    status                  VARCHAR(16) NOT NULL DEFAULT 'NEW',
    time_window_start       TIMESTAMPTZ NOT NULL,
    time_window_end         TIMESTAMPTZ NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen_at            TIMESTAMPTZ,
    version                 BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT uq_performance_insight_dedup_key UNIQUE (dedup_key),
    CONSTRAINT chk_performance_insight_diagnosis
        CHECK (diagnosis_type IN (
            'RESOURCE_CONTENTION', 'LOGIC_REGRESSION', 'CONFIG_MISMATCH',
            'CAPACITY_SHORTAGE', 'TRAFFIC_SHIFT', 'UNKNOWN')),
    CONSTRAINT chk_performance_insight_status
        CHECK (status IN ('NEW', 'ACKNOWLEDGED', 'ACTIONED', 'DISMISSED', 'FALSE_ALARM')),
    CONSTRAINT chk_performance_insight_time_window
        CHECK (time_window_end > time_window_start)
);

CREATE INDEX ix_performance_insight_env_created
    ON performance_insight (environment_id, created_at DESC);

CREATE INDEX ix_performance_insight_element_created
    ON performance_insight (element_id, created_at DESC);

CREATE INDEX ix_performance_insight_status_created
    ON performance_insight (status, created_at DESC);

-- Idempotency lookup: findByDedupKeyAndStatusIn(dedupKey, [NEW, ACKNOWLEDGED])
CREATE INDEX ix_performance_insight_dedup_status
    ON performance_insight (dedup_key, status)
    WHERE status IN ('NEW', 'ACKNOWLEDGED');

-- Partial index cho list insight đang active (feed chính của UI)
CREATE INDEX ix_performance_insight_active
    ON performance_insight (environment_id, created_at DESC)
    WHERE status = 'NEW';

COMMENT ON TABLE performance_insight IS
    'Insight phát hiện bởi Performance Anomaly Watch. Idempotent qua dedup_key (element + changeEvent + windowStart).';
COMMENT ON COLUMN performance_insight.dedup_key IS
    'UUID derived từ (element_id | change_event_id | time_window_start). Chặn sinh trùng khi cùng dịch chuyển lặp lại mỗi chu kỳ.';
COMMENT ON COLUMN performance_insight.signal_breakdown IS
    'JSON canonical: {"SIGNAL":{"v":value,"z":zScore,"w":weight}}. Dùng làm input cho LLM narrator và audit.';
COMMENT ON COLUMN performance_insight.topology_context IS
    'Compact string "CHANGE_TYPE@deltaMin(r=score); ..." — evidence link cho correlation.';
COMMENT ON COLUMN performance_insight.suggested_action_type IS
    'Gợi ý hành động có cấu trúc, KHÔNG tự động thực thi. Lifecycle: NEW -> ACKNOWLEDGED/ACTIONED/DISMISSED/FALSE_ALARM.';
COMMENT ON COLUMN performance_insight.provider_config_id IS
    'LLM provider resolved tại thời điểm tạo. NULL = không có provider active, narrator dùng fallback text.';
COMMENT ON COLUMN performance_insight.version IS
    'JPA @Version cho optimistic locking — chặn 2 watch cycle refresh cùng row.';


CREATE TABLE performance_ground_truth (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id          UUID NOT NULL REFERENCES environments(id),
    process_definition_id   UUID NOT NULL REFERENCES process_definitions(id),
    element_id              VARCHAR(255) NOT NULL,
    job_type                VARCHAR(255) NOT NULL,
    process_key             VARCHAR(255) NOT NULL,
    time_window_start       TIMESTAMPTZ NOT NULL,
    time_window_end         TIMESTAMPTZ NOT NULL,
    expected_diagnosis      VARCHAR(32) NOT NULL,
    source                  VARCHAR(16) NOT NULL,
    labeled_by              VARCHAR(255) NOT NULL,
    labeled_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT chk_performance_ground_truth_diagnosis
        CHECK (expected_diagnosis IN (
            'RESOURCE_CONTENTION', 'LOGIC_REGRESSION', 'CONFIG_MISMATCH',
            'CAPACITY_SHORTAGE', 'TRAFFIC_SHIFT', 'UNKNOWN')),
    CONSTRAINT chk_performance_ground_truth_source
        CHECK (source IN ('MANUAL', 'POSTMORTEM')),
    CONSTRAINT chk_performance_ground_truth_time_window
        CHECK (time_window_end > time_window_start)
);

-- Replay query: findByElementIdAndTimeWindowStartBetween(elementId, from, to)
CREATE INDEX ix_performance_ground_truth_element_window
    ON performance_ground_truth (element_id, time_window_start);

CREATE INDEX ix_performance_ground_truth_env_window
    ON performance_ground_truth (environment_id, time_window_start DESC);

CREATE INDEX ix_performance_ground_truth_process
    ON performance_ground_truth (process_definition_id, time_window_start DESC);

COMMENT ON TABLE performance_ground_truth IS
    'Label thủ công cho evaluation. expected_diagnosis=UNKNOWN dùng để đo silence correctness (A2 phải im lặng).';
COMMENT ON COLUMN performance_ground_truth.process_definition_id IS
    'Cần cho replay: PerformanceSignalReader đọc baseline và current theo (processDefinitionId, elementId, jobType).';
COMMENT ON COLUMN performance_ground_truth.job_type IS
    'Cần cho replay: StatBucket entity khóa theo (processDefinitionId, elementId, jobType).';
COMMENT ON COLUMN performance_ground_truth.source IS
    'MANUAL = label trực tiếp từ UI. POSTMORTEM = trích từ post-incident report sau khi xác nhận root cause.';
COMMENT ON COLUMN performance_ground_truth.labeled_by IS
    'Free text (email/username). Không FK tới users để bảo toàn audit trail khi user bị xóa.';