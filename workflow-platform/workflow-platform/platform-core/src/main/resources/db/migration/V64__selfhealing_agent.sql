-- 1. Agent tables
CREATE TABLE agent_sessions (
    id UUID PRIMARY KEY,
    environment_id UUID NOT NULL,
    failure_id UUID NOT NULL REFERENCES failures(id),
    status VARCHAR(32) NOT NULL,
    mode VARCHAR(16) NOT NULL,
    trigger_source VARCHAR(16) NOT NULL,
    provider_snapshot_id UUID,
    provider_snapshot VARCHAR(64),
    model_snapshot VARCHAR(128),
    autonomy_level VARCHAR(8) NOT NULL,
    briefing_json JSONB NOT NULL DEFAULT '{}',
    notes_json JSONB NOT NULL DEFAULT '[]',
    success_criteria_json JSONB,
    step_count INT NOT NULL DEFAULT 0,
    tokens_prompt BIGINT NOT NULL DEFAULT 0,
    tokens_completion BIGINT NOT NULL DEFAULT 0,
    write_count INT NOT NULL DEFAULT 0,
    resume_at TIMESTAMPTZ,
    waiting_on UUID,
    waiting_reason TEXT,
    lease_owner VARCHAR(128),
    lease_until TIMESTAMPTZ,
    transient_failures INT NOT NULL DEFAULT 0,
    finish_rejections INT NOT NULL DEFAULT 0,
    strikes INT NOT NULL DEFAULT 0,
    outcome VARCHAR(32),
    report_json JSONB,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

-- Unique 1 phiên active / failure
CREATE UNIQUE INDEX ux_agent_active_session_per_failure
    ON agent_sessions(failure_id)
    WHERE status IN ('QUEUED', 'RUNNING', 'WAITING_APPROVAL', 'WAITING_OBSERVATION', 'WAITING_HUMAN');

CREATE INDEX ix_agent_sessions_claim
    ON agent_sessions(status, resume_at) WHERE status = 'QUEUED';
CREATE INDEX ix_agent_sessions_env ON agent_sessions(environment_id);
CREATE INDEX ix_agent_sessions_failure ON agent_sessions(failure_id);

CREATE TABLE agent_steps (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES agent_sessions(id) ON DELETE CASCADE,
    seq INT NOT NULL,
    type VARCHAR(32) NOT NULL,
    role VARCHAR(16),
    content TEXT,
    tool_name VARCHAR(64),
    tool_args_json JSONB,
    tool_result_json JSONB,
    evidence_ref VARCHAR(16),
    policy_decision VARCHAR(32),
    risk_tier VARCHAR(16),
    tokens_in INT,
    tokens_out INT,
    latency_ms INT,
    status VARCHAR(16) NOT NULL DEFAULT 'OK',
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ux_step_session_seq UNIQUE (session_id, seq)
);

CREATE INDEX ix_agent_steps_session ON agent_steps(session_id, seq);

-- 2. Bổ sung cột
-- failures.status is VARCHAR(32) (V59), not an enum type, so adding the
-- INVESTIGATING state needs no schema change on the status column.

ALTER TABLE failures ADD COLUMN IF NOT EXISTS current_session_id UUID;

ALTER TABLE remediation_runs ADD COLUMN IF NOT EXISTS session_id UUID;
ALTER TABLE remediation_runs ADD COLUMN IF NOT EXISTS step_id UUID;
ALTER TABLE remediation_runs ADD COLUMN IF NOT EXISTS scope_json JSONB;
-- uq_rr_idempotency already exists (V59) with the same definition; do not create a duplicate.

ALTER TABLE llm_call_logs ADD COLUMN IF NOT EXISTS session_id UUID;
ALTER TABLE llm_call_logs ADD COLUMN IF NOT EXISTS step_id UUID;

ALTER TABLE error_catalog_entries ADD COLUMN IF NOT EXISTS playbook_json JSONB;

ALTER TABLE change_events ADD COLUMN IF NOT EXISTS environment_id UUID;
UPDATE change_events ce
SET environment_id = pi.environment_id
FROM process_instance_projection pi
WHERE ce.environment_id IS NULL
  AND ce.target_type = 'PROCESS_INSTANCE'
  AND pi.id::text = ce.target_id;
CREATE INDEX IF NOT EXISTS ix_change_events_env ON change_events(environment_id, changed_at);

ALTER TABLE selfhealing_environment_configs
    ADD COLUMN IF NOT EXISTS autonomy_level INT NOT NULL DEFAULT 1;
ALTER TABLE selfhealing_environment_configs
    ADD COLUMN IF NOT EXISTS registered_webhooks JSONB NOT NULL DEFAULT '[]';

-- 3. Data migration cho pipeline cũ
-- 3.1 TRIAGED cũ → DETECTED (để router pick up). CTE giữ đúng các row
-- vừa đổi để ghi transition, không phụ thuộc vào updated_at = NOW().
WITH moved AS (
    UPDATE failures SET status = 'DETECTED', updated_at = NOW()
    WHERE status = 'TRIAGED'
    RETURNING id
)
INSERT INTO failure_transitions (id, failure_id, from_status, to_status, reason, actor_type, occurred_at)
SELECT gen_random_uuid(), id, 'TRIAGED', 'DETECTED', 'migration-to-agent', 'SYSTEM', NOW()
FROM moved;

-- 3.2 Đang active khi upgrade → ESCALATED (không ai xử lý)
UPDATE failures SET status = 'ESCALATED', updated_at = NOW()
WHERE status IN ('AWAITING_APPROVAL', 'REMEDIATING', 'VERIFYING');

-- 3.3 Backfill playbook từ auto_policy (nếu có)
UPDATE error_catalog_entries
SET playbook_json = auto_policy
WHERE playbook_json IS NULL
  AND auto_policy IS NOT NULL
  AND auto_policy::text <> '{}';