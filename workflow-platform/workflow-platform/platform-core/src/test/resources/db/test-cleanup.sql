-- Dọn DB giữa các test E2E. @Sql BEFORE_TEST_METHOD chạy TRƯỚC @BeforeEach
-- nên sau cleanup: baseSetup tạo env/config mới, seedLlmProvider tạo provider mới.
TRUNCATE TABLE
    agent_steps,
    agent_sessions,
    remediation_runs,
    approval_tokens,
    failure_findings,
    failure_transitions,
    failure_instances,
    failures,
    incident_projection,
    job_records,
    llm_provider_configs,
    change_events,
    stat_buckets,
    error_catalog_entries,
    element_instance_projection,
    variable_projection,
    process_instance_projection,
    process_definitions,
    selfhealing_environment_configs,
    environments
RESTART IDENTITY CASCADE;