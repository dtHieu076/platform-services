--
-- PostgreSQL database dump
--

\restrict 9X1SPVziOaXWpxUl4YMwhbHSfCe1bWIfyovZ8mFNOfIEr2MEAsGmkaeJyoPoj3y

-- Dumped from database version 16.14
-- Dumped by pg_dump version 16.14

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: pgcrypto; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA public;


--
-- Name: EXTENSION pgcrypto; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION pgcrypto IS 'cryptographic functions';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: alert_notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.alert_notifications (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    alert_rule_id uuid NOT NULL,
    triggered_value numeric(18,4) NOT NULL,
    message text,
    sent_successfully boolean DEFAULT false NOT NULL,
    error_message text,
    triggered_at timestamp with time zone DEFAULT now() NOT NULL,
    environment_id uuid NOT NULL,
    payload_json jsonb NOT NULL
);


--
-- Name: alert_rules; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.alert_rules (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    metric_type character varying(100) NOT NULL,
    threshold_operator character varying(10) NOT NULL,
    threshold_value numeric(18,4) NOT NULL,
    window_minutes integer NOT NULL,
    notification_channel_id uuid NOT NULL,
    owner_team_id uuid,
    extra_filters jsonb,
    enabled boolean DEFAULT true NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    comparison_operator character varying(50) NOT NULL
);


--
-- Name: audit_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.audit_logs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid,
    actor_type character varying(50) NOT NULL,
    actor_user_id uuid,
    actor_service_id uuid,
    action character varying(255) NOT NULL,
    resource_type character varying(100) NOT NULL,
    resource_id character varying(255) NOT NULL,
    resource_name character varying(255),
    before_state jsonb,
    after_state jsonb,
    reason text,
    ip_address character varying(45),
    user_agent text,
    request_id character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: background_job_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.background_job_items (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    background_job_id uuid NOT NULL,
    item_key character varying(255) NOT NULL,
    status character varying(50) NOT NULL,
    error_message text,
    processed_at timestamp with time zone DEFAULT now() NOT NULL,
    job_id uuid NOT NULL
);


--
-- Name: background_jobs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.background_jobs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    job_type character varying(50) NOT NULL,
    status character varying(50) DEFAULT 'queued'::character varying NOT NULL,
    payload jsonb NOT NULL,
    result jsonb,
    error_message text,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    started_at timestamp with time zone,
    completed_at timestamp with time zone,
    processed_count integer DEFAULT 0 NOT NULL,
    matched_count integer DEFAULT 0 NOT NULL,
    affected_count integer DEFAULT 0 NOT NULL,
    failed_count integer DEFAULT 0 NOT NULL
);


--
-- Name: domain_event_outbox; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.domain_event_outbox (
    event_id uuid NOT NULL,
    event_type character varying(255) NOT NULL,
    source_module character varying(100),
    occurred_at timestamp with time zone NOT NULL,
    payload text NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    attempts integer DEFAULT 0 NOT NULL,
    last_error text,
    created_at timestamp with time zone NOT NULL,
    published_at timestamp with time zone
);


--
-- Name: environments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.environments (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(100) NOT NULL,
    display_name character varying(255) NOT NULL,
    description text,
    is_production boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: incident_comments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.incident_comments (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    incident_id uuid NOT NULL,
    comment text NOT NULL,
    commented_by uuid NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    content text NOT NULL,
    created_by uuid NOT NULL
);


--
-- Name: incidents; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.incidents (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    zeebe_incident_key bigint NOT NULL,
    process_instance_id uuid,
    job_id uuid,
    topic_id uuid,
    element_instance_key bigint,
    incident_type character varying(100) NOT NULL,
    incident_message text,
    status character varying(50) NOT NULL,
    retry_attempts integer DEFAULT 0 NOT NULL,
    last_retry_at timestamp with time zone,
    resolved_at timestamp with time zone,
    resolved_by uuid,
    resolution_note text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    "position" bigint DEFAULT 0 NOT NULL,
    process_definition_id uuid,
    zeebe_job_key bigint,
    element_id character varying(255)
);


--
-- Name: instance_token_moves; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.instance_token_moves (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    process_instance_id uuid NOT NULL,
    from_element_instance_key bigint NOT NULL,
    from_element_id character varying(255) NOT NULL,
    from_element_name character varying(255),
    to_element_id character varying(255) NOT NULL,
    to_element_name character varying(255),
    move_reason text NOT NULL,
    moved_by uuid NOT NULL,
    moved_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: jobs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.jobs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    zeebe_job_key bigint NOT NULL,
    process_instance_id uuid,
    element_instance_key bigint,
    topic_id uuid,
    activity_id character varying(255) NOT NULL,
    activity_name character varying(255),
    status character varying(50) NOT NULL,
    locked_by_service_id uuid,
    lock_expiry_time timestamp with time zone,
    worker_instance_id character varying(255),
    retry_count integer DEFAULT 0 NOT NULL,
    retry_remaining integer,
    error_message text,
    error_details text,
    error_code character varying(100),
    completed_at timestamp with time zone,
    processing_duration_ms integer,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    "position" bigint DEFAULT 0 NOT NULL,
    environment_id uuid,
    process_definition_id uuid,
    process_key character varying(255),
    business_key character varying(255),
    topic_name character varying(255),
    element_id character varying(255),
    element_name character varying(255),
    locked_by_service_name character varying(255),
    variables jsonb
);


--
-- Name: login_failures; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.login_failures (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    email character varying(255) NOT NULL,
    ip_address character varying(45),
    failed_attempts integer DEFAULT 0 NOT NULL,
    first_failure_at timestamp with time zone,
    locked_until timestamp with time zone
);


--
-- Name: notification_channels; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notification_channels (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    channel_type character varying(50) NOT NULL,
    config jsonb NOT NULL,
    enabled boolean DEFAULT true NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    type character varying(50) NOT NULL,
    config_json text NOT NULL
);


--
-- Name: password_reset_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.password_reset_tokens (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    token_hash character varying(255) NOT NULL,
    expires_at timestamp with time zone NOT NULL
);


--
-- Name: process_definition_versions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_definition_versions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    process_definition_id uuid NOT NULL,
    version_number integer NOT NULL,
    zeebe_deployment_key bigint NOT NULL,
    zeebe_process_definition_key bigint NOT NULL,
    bpmn_content text NOT NULL,
    bpmn_hash character varying(64) NOT NULL,
    deploy_source character varying(50) NOT NULL,
    migration_policy character varying(50),
    deployed_by uuid,
    deployed_at timestamp with time zone DEFAULT now() NOT NULL,
    change_summary text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: process_definitions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_definitions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    bpmn_process_id character varying(255) NOT NULL,
    name character varying(255) NOT NULL,
    description text,
    owner_team_id uuid,
    status character varying(50) DEFAULT 'active'::character varying NOT NULL,
    latest_version integer DEFAULT 1 NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    archived_at timestamp with time zone,
    archived_by uuid,
    archived_reason text
);


--
-- Name: process_instance_elements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_instance_elements (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    process_instance_id uuid NOT NULL,
    element_instance_key bigint NOT NULL,
    element_id character varying(255) NOT NULL,
    element_name character varying(255),
    element_type character varying(100) NOT NULL,
    state character varying(50) NOT NULL,
    entered_at timestamp with time zone NOT NULL,
    exited_at timestamp with time zone,
    assignee_service_id uuid,
    "position" bigint DEFAULT 0 NOT NULL,
    activated_at timestamp with time zone NOT NULL,
    completed_at timestamp with time zone
);


--
-- Name: process_instance_variables; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_instance_variables (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    process_instance_id uuid NOT NULL,
    variable_name character varying(255) NOT NULL,
    current_value jsonb NOT NULL,
    scope_element_instance_key bigint NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    "position" bigint DEFAULT 0 NOT NULL,
    variable_value jsonb NOT NULL
);


--
-- Name: process_instances; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_instances (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    zeebe_process_instance_key bigint NOT NULL,
    process_definition_id uuid NOT NULL,
    process_version integer NOT NULL,
    status character varying(50) NOT NULL,
    started_by_type character varying(50) NOT NULL,
    started_by_user_id uuid,
    started_by_service_id uuid,
    started_by_external_key character varying(255),
    business_key character varying(255),
    initial_variables jsonb,
    start_time timestamp with time zone DEFAULT now() NOT NULL,
    end_time timestamp with time zone,
    terminate_reason text,
    terminated_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    "position" bigint DEFAULT 0 NOT NULL,
    process_key character varying(255) NOT NULL,
    variables jsonb
);


--
-- Name: process_tags; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.process_tags (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    process_definition_id uuid NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    tag_master_id uuid NOT NULL
);


--
-- Name: revoked_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.revoked_tokens (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    token_hash character varying(64) NOT NULL,
    jti character varying(255),
    user_id uuid,
    revoked_at timestamp with time zone DEFAULT now() NOT NULL,
    expiry_at timestamp with time zone NOT NULL
);


--
-- Name: roles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.roles (
    name character varying(50) NOT NULL,
    display_name character varying(255) NOT NULL,
    description text
);


--
-- Name: service_credentials; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_credentials (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_id uuid NOT NULL,
    credential_type character varying(50) DEFAULT 'api_key'::character varying NOT NULL,
    api_key_prefix character varying(255) NOT NULL,
    secret_hash character varying(255) NOT NULL,
    status character varying(50) DEFAULT 'active'::character varying NOT NULL,
    issued_at timestamp with time zone DEFAULT now() NOT NULL,
    expires_at timestamp with time zone,
    revoked_at timestamp with time zone,
    revoked_by uuid,
    label character varying(255),
    issued_by uuid
);


--
-- Name: service_health_checks; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_health_checks (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_id uuid NOT NULL,
    checked_at timestamp with time zone DEFAULT now() NOT NULL,
    method character varying(50),
    success boolean,
    latency_ms integer,
    error_detail text,
    status character varying(50) NOT NULL,
    message text,
    metadata jsonb
);


--
-- Name: service_process_permissions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_process_permissions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_id uuid NOT NULL,
    process_definition_id uuid NOT NULL,
    granted_by uuid,
    granted_at timestamp with time zone DEFAULT now() NOT NULL,
    revoked_at timestamp with time zone
);


--
-- Name: service_topic_permissions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_topic_permissions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    service_id uuid NOT NULL,
    topic_id uuid NOT NULL,
    granted_by uuid,
    granted_at timestamp with time zone DEFAULT now() NOT NULL,
    revoked_at timestamp with time zone,
    topic_name character varying(255) NOT NULL
);


--
-- Name: services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.services (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    display_name character varying(255) NOT NULL,
    description text,
    owner_team_id uuid,
    status character varying(50) DEFAULT 'inactive'::character varying NOT NULL,
    communication_mode character varying(50) DEFAULT 'rest_polling'::character varying NOT NULL,
    max_concurrent_tasks integer,
    max_tasks_per_second numeric(10,2),
    last_heartbeat_at timestamp with time zone,
    connection_status character varying(50) DEFAULT 'offline'::character varying NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    deleted_at timestamp with time zone,
    suspension_reason text,
    kafka_command_topic character varying(255),
    kafka_result_topic character varying(255)
);


--
-- Name: sso_configurations; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sso_configurations (
    id uuid NOT NULL,
    provider character varying(50) NOT NULL,
    issuer_url character varying(2048) NOT NULL,
    client_id character varying(255) NOT NULL,
    client_secret text NOT NULL,
    redirect_uri character varying(2048) NOT NULL,
    enabled boolean DEFAULT false NOT NULL,
    updated_at timestamp with time zone NOT NULL
);


--
-- Name: sso_login_states; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sso_login_states (
    id uuid NOT NULL,
    state character varying(255) NOT NULL,
    pkce_verifier character varying(255) NOT NULL,
    pkce_challenge character varying(255) NOT NULL,
    redirect_uri character varying(2048) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    created_at timestamp with time zone NOT NULL
);


--
-- Name: sync_checkpoints; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sync_checkpoints (
    partition_id integer NOT NULL,
    last_record_position bigint NOT NULL,
    last_processed_at timestamp with time zone DEFAULT now() NOT NULL,
    consumer_instance character varying(255)
);


--
-- Name: system_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.system_configs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid,
    config_group character varying(100) NOT NULL,
    config_key character varying(255) NOT NULL,
    config_value text NOT NULL,
    is_secret boolean DEFAULT false NOT NULL,
    version integer DEFAULT 1 NOT NULL,
    previous_value text,
    updated_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: tags_master; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.tags_master (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(100) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: teams; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.teams (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(100) NOT NULL,
    display_name character varying(255) NOT NULL,
    description text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    deleted_at timestamp with time zone
);


--
-- Name: topic_configs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.topic_configs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    topic_id uuid NOT NULL,
    lock_timeout_ms integer DEFAULT 300000 NOT NULL,
    retry_max_count integer DEFAULT 3 NOT NULL,
    retry_backoff_strategy character varying(50) DEFAULT 'fixed'::character varying NOT NULL,
    retry_initial_interval_ms integer DEFAULT 5000 NOT NULL,
    retry_backoff_multiplier numeric(4,2) DEFAULT 2.0,
    retry_max_interval_ms integer,
    updated_by uuid,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    max_retry_count integer NOT NULL,
    retry_backoff_millis bigint NOT NULL,
    retry_timeout_millis bigint NOT NULL
);


--
-- Name: topics; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.topics (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    description text,
    owner_team_id uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    status character varying(50) DEFAULT 'active'::character varying NOT NULL
);


--
-- Name: user_password_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_password_history (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    password_hash character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: user_roles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_roles (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    role_name character varying(50) NOT NULL,
    granted_by uuid,
    granted_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: user_tasks; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_tasks (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    zeebe_user_task_key bigint NOT NULL,
    process_instance_id uuid NOT NULL,
    element_instance_key bigint NOT NULL,
    bpmn_element_id character varying(255) NOT NULL,
    bpmn_process_id character varying(255) NOT NULL,
    state character varying(50) NOT NULL,
    assignee character varying(255),
    candidate_groups jsonb,
    candidate_users jsonb,
    variables jsonb,
    form_key character varying(255),
    priority integer,
    due_date timestamp with time zone,
    follow_up_date timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    claimed_at timestamp with time zone,
    completed_at timestamp with time zone,
    "position" bigint NOT NULL,
    CONSTRAINT user_tasks_state_check CHECK (((state)::text = ANY ((ARRAY['created'::character varying, 'claimed'::character varying, 'completed'::character varying, 'canceled'::character varying])::text[])))
);


--
-- Name: user_team_scopes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_team_scopes (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    team_id uuid NOT NULL,
    granted_by uuid,
    granted_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    email character varying(255) NOT NULL,
    display_name character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    status character varying(50) DEFAULT 'active'::character varying NOT NULL,
    last_login_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    deleted_at timestamp with time zone,
    must_change_password boolean DEFAULT false NOT NULL
);


--
-- Name: webhook_delivery_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.webhook_delivery_logs (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    webhook_subscription_id uuid NOT NULL,
    event_type character varying(100) NOT NULL,
    payload text NOT NULL,
    http_status integer,
    success boolean DEFAULT false NOT NULL,
    attempt_number integer DEFAULT 1 NOT NULL,
    error_message text,
    delivered_at timestamp with time zone DEFAULT now() NOT NULL,
    environment_id uuid NOT NULL,
    payload_json text NOT NULL,
    status character varying(50) NOT NULL,
    attempt_count integer NOT NULL
);


--
-- Name: webhook_subscriptions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.webhook_subscriptions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    environment_id uuid NOT NULL,
    target_url text NOT NULL,
    event_types jsonb NOT NULL,
    scope_team_id uuid,
    scope_process_definition_id uuid,
    secret_encrypted text NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    event_types_json text NOT NULL,
    description text
);


--
-- Name: alert_notifications alert_notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_notifications
    ADD CONSTRAINT alert_notifications_pkey PRIMARY KEY (id);


--
-- Name: alert_rules alert_rules_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_rules
    ADD CONSTRAINT alert_rules_pkey PRIMARY KEY (id);


--
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


--
-- Name: background_job_items background_job_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.background_job_items
    ADD CONSTRAINT background_job_items_pkey PRIMARY KEY (id);


--
-- Name: background_jobs background_jobs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.background_jobs
    ADD CONSTRAINT background_jobs_pkey PRIMARY KEY (id);


--
-- Name: domain_event_outbox domain_event_outbox_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.domain_event_outbox
    ADD CONSTRAINT domain_event_outbox_pkey PRIMARY KEY (event_id);


--
-- Name: environments environments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.environments
    ADD CONSTRAINT environments_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: incident_comments incident_comments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_comments
    ADD CONSTRAINT incident_comments_pkey PRIMARY KEY (id);


--
-- Name: incidents incidents_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT incidents_pkey PRIMARY KEY (id);


--
-- Name: instance_token_moves instance_token_moves_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instance_token_moves
    ADD CONSTRAINT instance_token_moves_pkey PRIMARY KEY (id);


--
-- Name: jobs jobs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT jobs_pkey PRIMARY KEY (id);


--
-- Name: login_failures login_failures_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.login_failures
    ADD CONSTRAINT login_failures_pkey PRIMARY KEY (id);


--
-- Name: notification_channels notification_channels_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification_channels
    ADD CONSTRAINT notification_channels_pkey PRIMARY KEY (id);


--
-- Name: password_reset_tokens password_reset_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_pkey PRIMARY KEY (id);


--
-- Name: process_definition_versions process_definition_versions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definition_versions
    ADD CONSTRAINT process_definition_versions_pkey PRIMARY KEY (id);


--
-- Name: process_definitions process_definitions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definitions
    ADD CONSTRAINT process_definitions_pkey PRIMARY KEY (id);


--
-- Name: process_instance_elements process_instance_elements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_elements
    ADD CONSTRAINT process_instance_elements_pkey PRIMARY KEY (id);


--
-- Name: process_instance_variables process_instance_variables_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_variables
    ADD CONSTRAINT process_instance_variables_pkey PRIMARY KEY (id);


--
-- Name: process_instances process_instances_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT process_instances_pkey PRIMARY KEY (id);


--
-- Name: process_tags process_tags_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_tags
    ADD CONSTRAINT process_tags_pkey PRIMARY KEY (id);


--
-- Name: revoked_tokens revoked_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.revoked_tokens
    ADD CONSTRAINT revoked_tokens_pkey PRIMARY KEY (id);


--
-- Name: roles roles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (name);


--
-- Name: service_credentials service_credentials_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_credentials
    ADD CONSTRAINT service_credentials_pkey PRIMARY KEY (id);


--
-- Name: service_health_checks service_health_checks_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_health_checks
    ADD CONSTRAINT service_health_checks_pkey PRIMARY KEY (id);


--
-- Name: service_process_permissions service_process_permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_process_permissions
    ADD CONSTRAINT service_process_permissions_pkey PRIMARY KEY (id);


--
-- Name: service_topic_permissions service_topic_permissions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_topic_permissions
    ADD CONSTRAINT service_topic_permissions_pkey PRIMARY KEY (id);


--
-- Name: services services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_pkey PRIMARY KEY (id);


--
-- Name: sso_configurations sso_configurations_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sso_configurations
    ADD CONSTRAINT sso_configurations_pkey PRIMARY KEY (id);


--
-- Name: sso_login_states sso_login_states_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sso_login_states
    ADD CONSTRAINT sso_login_states_pkey PRIMARY KEY (id);


--
-- Name: sync_checkpoints sync_checkpoints_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sync_checkpoints
    ADD CONSTRAINT sync_checkpoints_pkey PRIMARY KEY (partition_id);


--
-- Name: system_configs system_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_configs
    ADD CONSTRAINT system_configs_pkey PRIMARY KEY (id);


--
-- Name: tags_master tags_master_name_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tags_master
    ADD CONSTRAINT tags_master_name_key UNIQUE (name);


--
-- Name: tags_master tags_master_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tags_master
    ADD CONSTRAINT tags_master_pkey PRIMARY KEY (id);


--
-- Name: teams teams_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.teams
    ADD CONSTRAINT teams_pkey PRIMARY KEY (id);


--
-- Name: topic_configs topic_configs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topic_configs
    ADD CONSTRAINT topic_configs_pkey PRIMARY KEY (id);


--
-- Name: topics topics_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topics
    ADD CONSTRAINT topics_pkey PRIMARY KEY (id);


--
-- Name: environments uq_environments_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.environments
    ADD CONSTRAINT uq_environments_name UNIQUE (name);


--
-- Name: incidents uq_incidents_zeebe_incident_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT uq_incidents_zeebe_incident_key UNIQUE (zeebe_incident_key);


--
-- Name: jobs uq_jobs_zeebe_job_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT uq_jobs_zeebe_job_key UNIQUE (zeebe_job_key);


--
-- Name: login_failures uq_login_failures_email; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.login_failures
    ADD CONSTRAINT uq_login_failures_email UNIQUE (email);


--
-- Name: process_definition_versions uq_pdv_definition_version; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definition_versions
    ADD CONSTRAINT uq_pdv_definition_version UNIQUE (process_definition_id, version_number);


--
-- Name: process_instance_elements uq_pie_element_instance_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_elements
    ADD CONSTRAINT uq_pie_element_instance_key UNIQUE (element_instance_key);


--
-- Name: process_instance_variables uq_piv_instance_name_scope; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_variables
    ADD CONSTRAINT uq_piv_instance_name_scope UNIQUE (process_instance_id, variable_name, scope_element_instance_key);


--
-- Name: process_instances uq_process_instances_zeebe_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT uq_process_instances_zeebe_key UNIQUE (zeebe_process_instance_key);


--
-- Name: process_tags uq_process_tags_definition_tag_master; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_tags
    ADD CONSTRAINT uq_process_tags_definition_tag_master UNIQUE (process_definition_id, tag_master_id);


--
-- Name: service_credentials uq_service_credentials_api_key_prefix; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_credentials
    ADD CONSTRAINT uq_service_credentials_api_key_prefix UNIQUE (api_key_prefix);


--
-- Name: sso_login_states uq_sso_login_states_state; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sso_login_states
    ADD CONSTRAINT uq_sso_login_states_state UNIQUE (state);


--
-- Name: system_configs uq_system_configs_group_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_configs
    ADD CONSTRAINT uq_system_configs_group_key UNIQUE (environment_id, config_group, config_key);


--
-- Name: teams uq_teams_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.teams
    ADD CONSTRAINT uq_teams_name UNIQUE (name);


--
-- Name: topic_configs uq_topic_configs_topic; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topic_configs
    ADD CONSTRAINT uq_topic_configs_topic UNIQUE (topic_id);


--
-- Name: topics uq_topics_env_name; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topics
    ADD CONSTRAINT uq_topics_env_name UNIQUE (environment_id, name);


--
-- Name: user_roles uq_user_roles_user_role; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_roles
    ADD CONSTRAINT uq_user_roles_user_role UNIQUE (user_id, role_name);


--
-- Name: user_team_scopes uq_user_team_scopes_user_team; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_team_scopes
    ADD CONSTRAINT uq_user_team_scopes_user_team UNIQUE (user_id, team_id);


--
-- Name: users uq_users_email; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT uq_users_email UNIQUE (email);


--
-- Name: user_password_history user_password_history_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_password_history
    ADD CONSTRAINT user_password_history_pkey PRIMARY KEY (id);


--
-- Name: user_roles user_roles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_roles
    ADD CONSTRAINT user_roles_pkey PRIMARY KEY (id);


--
-- Name: user_tasks user_tasks_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_tasks
    ADD CONSTRAINT user_tasks_pkey PRIMARY KEY (id);


--
-- Name: user_tasks user_tasks_zeebe_user_task_key_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_tasks
    ADD CONSTRAINT user_tasks_zeebe_user_task_key_key UNIQUE (zeebe_user_task_key);


--
-- Name: user_team_scopes user_team_scopes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_team_scopes
    ADD CONSTRAINT user_team_scopes_pkey PRIMARY KEY (id);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: webhook_delivery_logs webhook_delivery_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_delivery_logs
    ADD CONSTRAINT webhook_delivery_logs_pkey PRIMARY KEY (id);


--
-- Name: webhook_subscriptions webhook_subscriptions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_subscriptions
    ADD CONSTRAINT webhook_subscriptions_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_alert_notifications_environment; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_alert_notifications_environment ON public.alert_notifications USING btree (environment_id);


--
-- Name: idx_alert_notifications_rule; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_alert_notifications_rule ON public.alert_notifications USING btree (alert_rule_id);


--
-- Name: idx_alert_rules_environment; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_alert_rules_environment ON public.alert_rules USING btree (environment_id);


--
-- Name: idx_alert_rules_owner_team; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_alert_rules_owner_team ON public.alert_rules USING btree (owner_team_id);


--
-- Name: idx_audit_logs_action_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_logs_action_created ON public.audit_logs USING btree (action, created_at);


--
-- Name: idx_audit_logs_actor_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_logs_actor_user_created ON public.audit_logs USING btree (actor_user_id, created_at);


--
-- Name: idx_audit_logs_environment_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_logs_environment_created ON public.audit_logs USING btree (environment_id, created_at);


--
-- Name: idx_audit_logs_resource; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_logs_resource ON public.audit_logs USING btree (resource_type, resource_id);


--
-- Name: idx_background_job_items_job_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_background_job_items_job_id ON public.background_job_items USING btree (job_id);


--
-- Name: idx_background_jobs_created_by_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_background_jobs_created_by_created ON public.background_jobs USING btree (created_by, created_at);


--
-- Name: idx_background_jobs_type_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_background_jobs_type_status ON public.background_jobs USING btree (job_type, status);


--
-- Name: idx_bg_job_items_job_id_processed; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bg_job_items_job_id_processed ON public.background_job_items USING btree (background_job_id, processed_at);


--
-- Name: idx_domain_event_outbox_pending; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_domain_event_outbox_pending ON public.domain_event_outbox USING btree (status, occurred_at, event_id);


--
-- Name: idx_incident_comments_incident; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incident_comments_incident ON public.incident_comments USING btree (incident_id);


--
-- Name: idx_incidents_instance_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_instance_status ON public.incidents USING btree (process_instance_id, status);


--
-- Name: idx_incidents_status_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_status_created ON public.incidents USING btree (status, created_at);


--
-- Name: idx_incidents_topic_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_topic_status ON public.incidents USING btree (topic_id, status);


--
-- Name: idx_itm_from_element_instance_key; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_itm_from_element_instance_key ON public.instance_token_moves USING btree (from_element_instance_key);


--
-- Name: idx_itm_process_instance; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_itm_process_instance ON public.instance_token_moves USING btree (process_instance_id);


--
-- Name: idx_jobs_locked_by_service_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_jobs_locked_by_service_status ON public.jobs USING btree (locked_by_service_id, status);


--
-- Name: idx_jobs_process_instance; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_jobs_process_instance ON public.jobs USING btree (process_instance_id);


--
-- Name: idx_jobs_topic_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_jobs_topic_status ON public.jobs USING btree (topic_id, status);


--
-- Name: idx_login_failures_email; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_login_failures_email ON public.login_failures USING btree (email);


--
-- Name: idx_login_failures_locked_until; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_login_failures_locked_until ON public.login_failures USING btree (locked_until);


--
-- Name: idx_notification_channels_environment; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notification_channels_environment ON public.notification_channels USING btree (environment_id);


--
-- Name: idx_password_reset_tokens_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_tokens_expiry ON public.password_reset_tokens USING btree (expires_at);


--
-- Name: idx_password_reset_tokens_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_tokens_user ON public.password_reset_tokens USING btree (user_id);


--
-- Name: idx_pdv_process_definition; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pdv_process_definition ON public.process_definition_versions USING btree (process_definition_id);


--
-- Name: idx_pdv_zeebe_key; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pdv_zeebe_key ON public.process_definition_versions USING btree (zeebe_process_definition_key);


--
-- Name: idx_pie_instance_entered; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pie_instance_entered ON public.process_instance_elements USING btree (process_instance_id, entered_at);


--
-- Name: idx_pie_instance_state; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pie_instance_state ON public.process_instance_elements USING btree (process_instance_id, state);


--
-- Name: idx_process_definitions_owner_team; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_definitions_owner_team ON public.process_definitions USING btree (owner_team_id);


--
-- Name: idx_process_definitions_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_definitions_status ON public.process_definitions USING btree (status);


--
-- Name: idx_process_instances_business_key; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_instances_business_key ON public.process_instances USING btree (business_key);


--
-- Name: idx_process_instances_definition_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_instances_definition_status ON public.process_instances USING btree (process_definition_id, status);


--
-- Name: idx_process_instances_env_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_instances_env_status ON public.process_instances USING btree (environment_id, status);


--
-- Name: idx_process_instances_started_by_service; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_process_instances_started_by_service ON public.process_instances USING btree (started_by_service_id);


--
-- Name: idx_revoked_tokens_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_revoked_tokens_expiry ON public.revoked_tokens USING btree (expiry_at);


--
-- Name: idx_revoked_tokens_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_revoked_tokens_user ON public.revoked_tokens USING btree (user_id);


--
-- Name: idx_service_credentials_prefix_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_service_credentials_prefix_status ON public.service_credentials USING btree (api_key_prefix, status);


--
-- Name: idx_service_credentials_service_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_service_credentials_service_status ON public.service_credentials USING btree (service_id, status);


--
-- Name: idx_services_communication_mode; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_services_communication_mode ON public.services USING btree (communication_mode);


--
-- Name: idx_shc_service_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_shc_service_time ON public.service_health_checks USING btree (service_id, checked_at DESC);


--
-- Name: idx_spp_process_definition; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_spp_process_definition ON public.service_process_permissions USING btree (process_definition_id);


--
-- Name: idx_spp_service; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_spp_service ON public.service_process_permissions USING btree (service_id);


--
-- Name: idx_sso_configurations_updated_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sso_configurations_updated_at ON public.sso_configurations USING btree (updated_at DESC);


--
-- Name: idx_sso_login_states_expires_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sso_login_states_expires_at ON public.sso_login_states USING btree (expires_at);


--
-- Name: idx_stp_service; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stp_service ON public.service_topic_permissions USING btree (service_id);


--
-- Name: idx_stp_service_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stp_service_active ON public.service_topic_permissions USING btree (service_id) WHERE (revoked_at IS NULL);


--
-- Name: idx_stp_topic; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stp_topic ON public.service_topic_permissions USING btree (topic_id);


--
-- Name: idx_system_configs_environment; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_system_configs_environment ON public.system_configs USING btree (environment_id);


--
-- Name: idx_topics_owner_team; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_topics_owner_team ON public.topics USING btree (owner_team_id);


--
-- Name: idx_uph_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_uph_user_created ON public.user_password_history USING btree (user_id, created_at DESC);


--
-- Name: idx_user_roles_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_roles_user ON public.user_roles USING btree (user_id);


--
-- Name: idx_user_tasks_assignee_state; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_assignee_state ON public.user_tasks USING btree (assignee, state);


--
-- Name: idx_user_tasks_candidate_groups; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_candidate_groups ON public.user_tasks USING gin (candidate_groups);


--
-- Name: idx_user_tasks_candidate_users; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_candidate_users ON public.user_tasks USING gin (candidate_users);


--
-- Name: idx_user_tasks_env_state; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_env_state ON public.user_tasks USING btree (environment_id, state);


--
-- Name: idx_user_tasks_instance; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_instance ON public.user_tasks USING btree (process_instance_id);


--
-- Name: idx_user_tasks_pending; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_pending ON public.user_tasks USING btree (assignee) WHERE ((state)::text = ANY ((ARRAY['created'::character varying, 'claimed'::character varying])::text[]));


--
-- Name: idx_user_tasks_state_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_tasks_state_created ON public.user_tasks USING btree (state, created_at);


--
-- Name: idx_user_team_scopes_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_team_scopes_user ON public.user_team_scopes USING btree (user_id);


--
-- Name: idx_webhook_delivery_logs_subscription; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_webhook_delivery_logs_subscription ON public.webhook_delivery_logs USING btree (webhook_subscription_id);


--
-- Name: idx_webhook_subscriptions_environment; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_webhook_subscriptions_environment ON public.webhook_subscriptions USING btree (environment_id);


--
-- Name: uq_password_reset_tokens_hash; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_password_reset_tokens_hash ON public.password_reset_tokens USING btree (token_hash);


--
-- Name: uq_process_definitions_env_key; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_process_definitions_env_key ON public.process_definitions USING btree (environment_id, bpmn_process_id) WHERE (archived_at IS NULL);


--
-- Name: uq_revoked_tokens_hash; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_revoked_tokens_hash ON public.revoked_tokens USING btree (token_hash);


--
-- Name: uq_services_env_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_services_env_name ON public.services USING btree (environment_id, name) WHERE (deleted_at IS NULL);


--
-- Name: uq_services_env_name_lower; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_services_env_name_lower ON public.services USING btree (environment_id, lower((name)::text)) WHERE (deleted_at IS NULL);


--
-- Name: uq_stp_active_service_topic; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_stp_active_service_topic ON public.service_topic_permissions USING btree (service_id, topic_id) WHERE (revoked_at IS NULL);


--
-- Name: alert_notifications alert_notifications_alert_rule_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_notifications
    ADD CONSTRAINT alert_notifications_alert_rule_id_fkey FOREIGN KEY (alert_rule_id) REFERENCES public.alert_rules(id);


--
-- Name: alert_rules alert_rules_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_rules
    ADD CONSTRAINT alert_rules_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: alert_rules alert_rules_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_rules
    ADD CONSTRAINT alert_rules_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: alert_rules alert_rules_notification_channel_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_rules
    ADD CONSTRAINT alert_rules_notification_channel_id_fkey FOREIGN KEY (notification_channel_id) REFERENCES public.notification_channels(id);


--
-- Name: alert_rules alert_rules_owner_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_rules
    ADD CONSTRAINT alert_rules_owner_team_id_fkey FOREIGN KEY (owner_team_id) REFERENCES public.teams(id);


--
-- Name: audit_logs audit_logs_actor_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_actor_service_id_fkey FOREIGN KEY (actor_service_id) REFERENCES public.services(id);


--
-- Name: audit_logs audit_logs_actor_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_actor_user_id_fkey FOREIGN KEY (actor_user_id) REFERENCES public.users(id);


--
-- Name: audit_logs audit_logs_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_logs
    ADD CONSTRAINT audit_logs_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: background_jobs background_jobs_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.background_jobs
    ADD CONSTRAINT background_jobs_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: alert_notifications fk_alert_notifications_environment; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.alert_notifications
    ADD CONSTRAINT fk_alert_notifications_environment FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: background_job_items fk_bg_job_items_job; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.background_job_items
    ADD CONSTRAINT fk_bg_job_items_job FOREIGN KEY (background_job_id) REFERENCES public.background_jobs(id) ON DELETE CASCADE;


--
-- Name: incident_comments fk_incident_comments_commented_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_comments
    ADD CONSTRAINT fk_incident_comments_commented_by FOREIGN KEY (commented_by) REFERENCES public.users(id);


--
-- Name: incident_comments fk_incident_comments_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_comments
    ADD CONSTRAINT fk_incident_comments_created_by FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: incidents fk_incidents_process_definition; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT fk_incidents_process_definition FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: incidents fk_incidents_resolved_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT fk_incidents_resolved_by FOREIGN KEY (resolved_by) REFERENCES public.users(id);


--
-- Name: incidents fk_incidents_topic; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT fk_incidents_topic FOREIGN KEY (topic_id) REFERENCES public.topics(id);


--
-- Name: instance_token_moves fk_itm_moved_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instance_token_moves
    ADD CONSTRAINT fk_itm_moved_by FOREIGN KEY (moved_by) REFERENCES public.users(id);


--
-- Name: jobs fk_jobs_environment; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT fk_jobs_environment FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: jobs fk_jobs_locked_by_service; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT fk_jobs_locked_by_service FOREIGN KEY (locked_by_service_id) REFERENCES public.services(id);


--
-- Name: jobs fk_jobs_process_definition; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT fk_jobs_process_definition FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: jobs fk_jobs_topic; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT fk_jobs_topic FOREIGN KEY (topic_id) REFERENCES public.topics(id);


--
-- Name: process_definition_versions fk_pdv_deployed_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definition_versions
    ADD CONSTRAINT fk_pdv_deployed_by FOREIGN KEY (deployed_by) REFERENCES public.users(id);


--
-- Name: process_instance_elements fk_pie_assignee_service; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_elements
    ADD CONSTRAINT fk_pie_assignee_service FOREIGN KEY (assignee_service_id) REFERENCES public.services(id);


--
-- Name: process_definitions fk_process_definitions_archived_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definitions
    ADD CONSTRAINT fk_process_definitions_archived_by FOREIGN KEY (archived_by) REFERENCES public.users(id);


--
-- Name: process_definitions fk_process_definitions_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definitions
    ADD CONSTRAINT fk_process_definitions_created_by FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: process_instances fk_process_instances_started_by_service; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT fk_process_instances_started_by_service FOREIGN KEY (started_by_service_id) REFERENCES public.services(id);


--
-- Name: process_instances fk_process_instances_started_by_user; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT fk_process_instances_started_by_user FOREIGN KEY (started_by_user_id) REFERENCES public.users(id);


--
-- Name: process_instances fk_process_instances_terminated_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT fk_process_instances_terminated_by FOREIGN KEY (terminated_by) REFERENCES public.users(id);


--
-- Name: process_tags fk_process_tags_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_tags
    ADD CONSTRAINT fk_process_tags_created_by FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: process_tags fk_process_tags_tag_master; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_tags
    ADD CONSTRAINT fk_process_tags_tag_master FOREIGN KEY (tag_master_id) REFERENCES public.tags_master(id);


--
-- Name: service_credentials fk_service_credentials_revoked_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_credentials
    ADD CONSTRAINT fk_service_credentials_revoked_by FOREIGN KEY (revoked_by) REFERENCES public.users(id);


--
-- Name: services fk_services_created_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT fk_services_created_by FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: system_configs fk_system_configs_updated_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_configs
    ADD CONSTRAINT fk_system_configs_updated_by FOREIGN KEY (updated_by) REFERENCES public.users(id);


--
-- Name: topic_configs fk_topic_configs_updated_by; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topic_configs
    ADD CONSTRAINT fk_topic_configs_updated_by FOREIGN KEY (updated_by) REFERENCES public.users(id);


--
-- Name: topics fk_topics_owner_team; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topics
    ADD CONSTRAINT fk_topics_owner_team FOREIGN KEY (owner_team_id) REFERENCES public.teams(id);


--
-- Name: webhook_delivery_logs fk_webhook_delivery_logs_environment; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_delivery_logs
    ADD CONSTRAINT fk_webhook_delivery_logs_environment FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: incident_comments incident_comments_incident_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_comments
    ADD CONSTRAINT incident_comments_incident_id_fkey FOREIGN KEY (incident_id) REFERENCES public.incidents(id);


--
-- Name: incidents incidents_job_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT incidents_job_id_fkey FOREIGN KEY (job_id) REFERENCES public.jobs(id);


--
-- Name: incidents incidents_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incidents
    ADD CONSTRAINT incidents_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: instance_token_moves instance_token_moves_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instance_token_moves
    ADD CONSTRAINT instance_token_moves_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: jobs jobs_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.jobs
    ADD CONSTRAINT jobs_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: notification_channels notification_channels_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification_channels
    ADD CONSTRAINT notification_channels_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: notification_channels notification_channels_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification_channels
    ADD CONSTRAINT notification_channels_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: password_reset_tokens password_reset_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: process_definition_versions process_definition_versions_process_definition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definition_versions
    ADD CONSTRAINT process_definition_versions_process_definition_id_fkey FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: process_definitions process_definitions_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definitions
    ADD CONSTRAINT process_definitions_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: process_definitions process_definitions_owner_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_definitions
    ADD CONSTRAINT process_definitions_owner_team_id_fkey FOREIGN KEY (owner_team_id) REFERENCES public.teams(id);


--
-- Name: process_instance_elements process_instance_elements_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_elements
    ADD CONSTRAINT process_instance_elements_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: process_instance_variables process_instance_variables_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instance_variables
    ADD CONSTRAINT process_instance_variables_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: process_instances process_instances_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT process_instances_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: process_instances process_instances_process_definition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_instances
    ADD CONSTRAINT process_instances_process_definition_id_fkey FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: process_tags process_tags_process_definition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.process_tags
    ADD CONSTRAINT process_tags_process_definition_id_fkey FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: revoked_tokens revoked_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.revoked_tokens
    ADD CONSTRAINT revoked_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: service_credentials service_credentials_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_credentials
    ADD CONSTRAINT service_credentials_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: service_health_checks service_health_checks_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_health_checks
    ADD CONSTRAINT service_health_checks_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: service_process_permissions service_process_permissions_process_definition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_process_permissions
    ADD CONSTRAINT service_process_permissions_process_definition_id_fkey FOREIGN KEY (process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: service_process_permissions service_process_permissions_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_process_permissions
    ADD CONSTRAINT service_process_permissions_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: service_topic_permissions service_topic_permissions_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_topic_permissions
    ADD CONSTRAINT service_topic_permissions_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id);


--
-- Name: service_topic_permissions service_topic_permissions_topic_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_topic_permissions
    ADD CONSTRAINT service_topic_permissions_topic_id_fkey FOREIGN KEY (topic_id) REFERENCES public.topics(id);


--
-- Name: services services_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: services services_owner_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_owner_team_id_fkey FOREIGN KEY (owner_team_id) REFERENCES public.teams(id);


--
-- Name: system_configs system_configs_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_configs
    ADD CONSTRAINT system_configs_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: topic_configs topic_configs_topic_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topic_configs
    ADD CONSTRAINT topic_configs_topic_id_fkey FOREIGN KEY (topic_id) REFERENCES public.topics(id);


--
-- Name: topics topics_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topics
    ADD CONSTRAINT topics_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: topics topics_owner_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.topics
    ADD CONSTRAINT topics_owner_team_id_fkey FOREIGN KEY (owner_team_id) REFERENCES public.teams(id);


--
-- Name: user_password_history user_password_history_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_password_history
    ADD CONSTRAINT user_password_history_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: user_roles user_roles_role_name_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_roles
    ADD CONSTRAINT user_roles_role_name_fkey FOREIGN KEY (role_name) REFERENCES public.roles(name);


--
-- Name: user_roles user_roles_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_roles
    ADD CONSTRAINT user_roles_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: user_tasks user_tasks_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_tasks
    ADD CONSTRAINT user_tasks_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: user_tasks user_tasks_process_instance_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_tasks
    ADD CONSTRAINT user_tasks_process_instance_id_fkey FOREIGN KEY (process_instance_id) REFERENCES public.process_instances(id);


--
-- Name: user_team_scopes user_team_scopes_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_team_scopes
    ADD CONSTRAINT user_team_scopes_team_id_fkey FOREIGN KEY (team_id) REFERENCES public.teams(id);


--
-- Name: user_team_scopes user_team_scopes_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_team_scopes
    ADD CONSTRAINT user_team_scopes_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: webhook_delivery_logs webhook_delivery_logs_webhook_subscription_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_delivery_logs
    ADD CONSTRAINT webhook_delivery_logs_webhook_subscription_id_fkey FOREIGN KEY (webhook_subscription_id) REFERENCES public.webhook_subscriptions(id);


--
-- Name: webhook_subscriptions webhook_subscriptions_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_subscriptions
    ADD CONSTRAINT webhook_subscriptions_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: webhook_subscriptions webhook_subscriptions_environment_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_subscriptions
    ADD CONSTRAINT webhook_subscriptions_environment_id_fkey FOREIGN KEY (environment_id) REFERENCES public.environments(id);


--
-- Name: webhook_subscriptions webhook_subscriptions_scope_process_definition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_subscriptions
    ADD CONSTRAINT webhook_subscriptions_scope_process_definition_id_fkey FOREIGN KEY (scope_process_definition_id) REFERENCES public.process_definitions(id);


--
-- Name: webhook_subscriptions webhook_subscriptions_scope_team_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.webhook_subscriptions
    ADD CONSTRAINT webhook_subscriptions_scope_team_id_fkey FOREIGN KEY (scope_team_id) REFERENCES public.teams(id);


--
-- PostgreSQL database dump complete
--

\unrestrict 9X1SPVziOaXWpxUl4YMwhbHSfCe1bWIfyovZ8mFNOfIEr2MEAsGmkaeJyoPoj3y

