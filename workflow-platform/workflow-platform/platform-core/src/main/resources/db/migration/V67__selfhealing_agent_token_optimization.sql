ALTER TABLE agent_steps
    ADD COLUMN IF NOT EXISTS tool_calls_json       jsonb,
    ADD COLUMN IF NOT EXISTS tool_call_id          varchar(64),
    ADD COLUMN IF NOT EXISTS tool_result_full_json jsonb,
    ADD COLUMN IF NOT EXISTS tokens_cached         integer;

ALTER TABLE agent_sessions
    ADD COLUMN IF NOT EXISTS tokens_cached         bigint  NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS compacted_until_seq   integer NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS frozen_tools_json     jsonb;