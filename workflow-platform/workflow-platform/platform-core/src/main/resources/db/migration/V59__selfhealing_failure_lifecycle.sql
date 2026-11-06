CREATE TABLE failures (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    fingerprint VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DETECTED',
    severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    process_definition_id UUID REFERENCES process_definitions(id),
    process_definition_version INTEGER,
    element_id VARCHAR(255),
    job_type VARCHAR(255),
    affected_instance_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    affected_instance_count INTEGER NOT NULL DEFAULT 0,
    context_pack_ref VARCHAR(255),
    classification_source VARCHAR(16),
    diagnosis JSONB,
    impact JSONB,
    owner_team_id UUID REFERENCES teams(id),
    sla_deadline TIMESTAMPTZ,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    triaged_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_failures_fingerprint_status ON failures (fingerprint, status);
CREATE INDEX idx_failures_status_severity_detected ON failures (status, severity, detected_at DESC);
CREATE INDEX idx_failures_sla_deadline ON failures (sla_deadline) WHERE resolved_at IS NULL;
CREATE INDEX idx_failures_env_status ON failures (environment_id, status);

CREATE TABLE failure_instances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    failure_id UUID NOT NULL REFERENCES failures(id) ON DELETE CASCADE,
    process_instance_id UUID NOT NULL,
    evidence_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_failure_instances UNIQUE (failure_id, process_instance_id)
);

CREATE INDEX idx_failure_instances_failure ON failure_instances (failure_id);
CREATE INDEX idx_failure_instances_pi ON failure_instances (process_instance_id);

CREATE TABLE failure_transitions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    failure_id UUID NOT NULL REFERENCES failures(id) ON DELETE CASCADE,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    reason TEXT,
    actor_id UUID,
    actor_type VARCHAR(32),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_failure_transitions_failure ON failure_transitions (failure_id, occurred_at);

CREATE TABLE failure_findings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    failure_id UUID NOT NULL REFERENCES failures(id) ON DELETE CASCADE,
    evidence_id VARCHAR(32) NOT NULL,
    evidence_group VARCHAR(32) NOT NULL,
    content TEXT NOT NULL,
    data_ref VARCHAR(500),
    confidence DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_failure_findings UNIQUE (failure_id, evidence_id)
);

CREATE INDEX idx_failure_findings_failure ON failure_findings (failure_id);

CREATE TABLE error_catalog_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id UUID NOT NULL REFERENCES environments(id),
    code VARCHAR(100) NOT NULL,
    scope_process_definition_id UUID REFERENCES process_definitions(id),
    scope_job_type VARCHAR(255),
    match_conditions JSONB NOT NULL DEFAULT '{}'::jsonb,
    business_meaning TEXT,
    owner_id UUID,
    severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    sla_hours INTEGER,
    handling_plan TEXT,
    auto_policy JSONB NOT NULL DEFAULT '{}'::jsonb,
    source VARCHAR(16) NOT NULL DEFAULT 'MANUAL',
    suggestion_status VARCHAR(16),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ece_scope_pd ON error_catalog_entries (scope_process_definition_id);
CREATE INDEX idx_ece_scope_jt ON error_catalog_entries (scope_job_type);
CREATE INDEX idx_ece_source_status ON error_catalog_entries (source, suggestion_status);
CREATE INDEX idx_ece_env_enabled ON error_catalog_entries (environment_id, enabled);
CREATE UNIQUE INDEX uq_ece_code_scope ON error_catalog_entries (
    environment_id, code,
    COALESCE(scope_process_definition_id, '00000000-0000-0000-0000-000000000000'::uuid),
    COALESCE(scope_job_type, '')
);

CREATE TABLE remediation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    failure_id UUID NOT NULL REFERENCES failures(id) ON DELETE CASCADE,
    action_type VARCHAR(32) NOT NULL,
    params JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    policy_decision VARCHAR(64),
    policy_reason TEXT,
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    executed_at TIMESTAMPTZ,
    execution_result JSONB,
    verification_result JSONB,
    verified_at TIMESTAMPTZ,
    attempt_count INTEGER NOT NULL DEFAULT 1,
    idempotency_key VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_rr_failure ON remediation_runs (failure_id, created_at DESC);
CREATE INDEX idx_rr_status ON remediation_runs (status);
CREATE UNIQUE INDEX uq_rr_idempotency ON remediation_runs (idempotency_key) WHERE idempotency_key IS NOT NULL;
CREATE UNIQUE INDEX uq_rr_active_per_failure ON remediation_runs (failure_id)
    WHERE status IN ('PENDING', 'AWAITING_APPROVAL', 'EXECUTING', 'VERIFYING');

CREATE TABLE approval_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    failure_id UUID NOT NULL REFERENCES failures(id) ON DELETE CASCADE,
    remediation_run_id UUID NOT NULL REFERENCES remediation_runs(id) ON DELETE CASCADE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    used_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_at_failure ON approval_tokens (failure_id);
CREATE INDEX idx_at_expiry ON approval_tokens (expires_at) WHERE used_at IS NULL;

CREATE TABLE job_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    zeebe_job_key BIGINT NOT NULL UNIQUE,
    process_instance_id UUID,
    element_id VARCHAR(255),
    topic_name VARCHAR(255),
    worker_id VARCHAR(255),
    service_id UUID,
    state VARCHAR(32) NOT NULL DEFAULT 'CREATED',
    retry_count INTEGER NOT NULL DEFAULT 0,
    retry_remaining INTEGER,
    error_class VARCHAR(255),
    error_message TEXT,
    duration_ms INTEGER,
    metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    worker_log_bundle_ref UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    activated_at TIMESTAMPTZ,
    sent_to_worker_at TIMESTAMPTZ,
    worker_received_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_jr_pi ON job_records (process_instance_id);
CREATE INDEX idx_jr_worker ON job_records (worker_id);
CREATE INDEX idx_jr_state_created ON job_records (state, created_at DESC);
CREATE INDEX idx_jr_topic ON job_records (topic_name);

CREATE TABLE change_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type VARCHAR(32) NOT NULL,
    target_id VARCHAR(255) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    actor_id UUID,
    diff_summary_json JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_ce_type_changed ON change_events (event_type, changed_at DESC);
CREATE INDEX idx_ce_target ON change_events (target_type, target_id);

CREATE TABLE worker_log_bundles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_key BIGINT NOT NULL,
    worker_id VARCHAR(255),
    captured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    log_lines_text TEXT,
    stack_trace_text TEXT,
    source VARCHAR(16) NOT NULL DEFAULT 'PUSH',
    redaction_applied BOOLEAN NOT NULL DEFAULT false
);

CREATE INDEX idx_wlb_job ON worker_log_bundles (job_key);
CREATE INDEX idx_wlb_worker ON worker_log_bundles (worker_id);

CREATE TABLE stat_buckets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    process_definition_id UUID NOT NULL,
    element_id VARCHAR(255) NOT NULL,
    job_type VARCHAR(255) NOT NULL,
    bucket_start TIMESTAMPTZ NOT NULL,
    bucket_duration_minutes INTEGER NOT NULL,
    total_jobs BIGINT NOT NULL DEFAULT 0,
    failed_jobs BIGINT NOT NULL DEFAULT 0,
    p50_ms INTEGER,
    p95_ms INTEGER,
    p99_ms INTEGER,
    avg_ms INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_stat_bucket UNIQUE (
        process_definition_id, element_id, job_type, bucket_start, bucket_duration_minutes)
);

CREATE INDEX idx_sb_lookup ON stat_buckets
    (process_definition_id, element_id, job_type, bucket_start DESC);

CREATE TABLE llm_call_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purpose VARCHAR(64) NOT NULL,
    provider VARCHAR(64),
    model VARCHAR(128),
    prompt_tokens INTEGER,
    completion_tokens INTEGER,
    latency_ms INTEGER,
    outcome VARCHAR(32) NOT NULL,
    failure_id UUID,
    redacted_prompt_hash VARCHAR(64),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_lcl_occurred ON llm_call_logs (occurred_at DESC);
CREATE INDEX idx_lcl_failure ON llm_call_logs (failure_id);
CREATE INDEX idx_lcl_outcome ON llm_call_logs (outcome);