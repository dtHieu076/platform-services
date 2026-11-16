ALTER TABLE agent_sessions
    ADD COLUMN IF NOT EXISTS estimated_manual_minutes INT,
    ADD COLUMN IF NOT EXISTS human_touches_count INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS auto_actions_count INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS report_markdown TEXT;

COMMENT ON COLUMN agent_sessions.estimated_manual_minutes IS
    'Heuristic estimate manual effort (phút) nếu không có agent — dùng cho ROI.';
COMMENT ON COLUMN agent_sessions.human_touches_count IS
    'Số lần human can thiệp (ask_human + approval + manual resolve).';
COMMENT ON COLUMN agent_sessions.auto_actions_count IS
    'Số action agent tự chạy không cần approval (policy=AUTO).';
COMMENT ON COLUMN agent_sessions.report_markdown IS
    'Post-incident report render sẵn từ AgentReport — dùng cho export.';

    -- Mở rộng diagnosis_type constraint cho 3 giá trị mới
ALTER TABLE performance_insight DROP CONSTRAINT IF EXISTS chk_performance_insight_diagnosis;

ALTER TABLE performance_insight
    ADD CONSTRAINT chk_performance_insight_diagnosis
    CHECK (diagnosis_type IN (
        'RESOURCE_CONTENTION',
        'LOGIC_REGRESSION',
        'CONFIG_MISMATCH',
        'CAPACITY_SHORTAGE',
        'TRAFFIC_SHIFT',
        'DEGRADING_TREND',
        'IDLE_WORKER',
        'UNUSED_ELEMENT',
        'UNKNOWN'
    ));