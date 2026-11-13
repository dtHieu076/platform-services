-- Agent plans: explicit multi-step plan per agent session, created by the
-- make_plan control tool. At most 1 ACTIVE plan per session — a replan
-- requires abandoning the previous one, which bumps the version counter.
-- Steps are stored as JSONB because admin UI reads a plan as a single
-- snapshot; no cross-plan step queries are needed.

CREATE TABLE agent_plans (
    id            UUID         PRIMARY KEY,
    session_id    UUID         NOT NULL
                               REFERENCES agent_sessions(id) ON DELETE CASCADE,
    version       INT          NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    rationale     TEXT,
    steps         JSONB        NOT NULL DEFAULT '[]'::jsonb,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    completed_at  TIMESTAMPTZ,

    CONSTRAINT chk_agent_plans_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'ABANDONED')),
    CONSTRAINT chk_agent_plans_version
        CHECK (version >= 1)
);

-- Enforce 1 ACTIVE plan per session. A second make_plan while one is ACTIVE
-- must fail — the app surfaces this as ACTIVE_PLAN_EXISTS and forces the
-- agent to abandon first.
CREATE UNIQUE INDEX ux_agent_active_plan_per_sessio
    ON agent_plans (session_id)
    WHERE status = 'ACTIVE';

-- Fetch latest plan for admin UI (any status, highest version per session).
CREATE INDEX ix_agent_plans_session
    ON agent_plans (session_id, version DESC);

COMMENT ON TABLE agent_plans IS
    'Explicit multi-step plan per agent session, created by make_plan. '
    'At most 1 ACTIVE per session; a new plan requires abandoning the previous one.';

COMMENT ON COLUMN agent_plans.version IS
    'Monotonic within a session; increments on every replan.';

COMMENT ON COLUMN agent_plans.steps IS
    'Ordered list of PlanStep records: '
    '{index, description, expectedTool, expectedParams, status, outcome, '
    ' evidenceRefs, startedAt, completedAt}.';

COMMENT ON COLUMN agent_plans.status IS
    'ACTIVE while being executed; COMPLETED when all steps reached a terminal '
    'state (DONE/SKIPPED); ABANDONED when replaced or the session ended unsuccessfully.';

COMMENT ON COLUMN agent_plans.completed_at IS
    'Set when status transitions to COMPLETED or ABANDONED.';