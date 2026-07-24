-- Create table to hold synchronized Zeebe User Task records
CREATE TABLE user_tasks (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    environment_id          UUID NOT NULL REFERENCES environments(id),
    zeebe_user_task_key     BIGINT NOT NULL UNIQUE,
    process_instance_id     UUID NOT NULL REFERENCES process_instances(id),
    element_instance_key    BIGINT NOT NULL,
    bpmn_element_id         VARCHAR(255) NOT NULL,
    bpmn_process_id         VARCHAR(255) NOT NULL,
    state                   VARCHAR(50) NOT NULL 
                            CHECK (state IN ('created','claimed','completed','canceled')),
    assignee                VARCHAR(255),
    candidate_groups        JSONB,
    candidate_users         JSONB,
    variables               JSONB,
    form_key                VARCHAR(255),
    priority                INT,
    due_date                TIMESTAMPTZ,
    follow_up_date          TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    claimed_at              TIMESTAMPTZ,
    completed_at            TIMESTAMPTZ,
    position                BIGINT NOT NULL
);

-- Optimize searches for active tasks assigned to specific users
CREATE INDEX idx_user_tasks_assignee_state    ON user_tasks (assignee, state);

-- Optimize process instance tracking
CREATE INDEX idx_user_tasks_instance          ON user_tasks (process_instance_id);

-- Optimize multi-tenant scope filtering
CREATE INDEX idx_user_tasks_env_state         ON user_tasks (environment_id, state);

-- Optimize order-by creation date queries
CREATE INDEX idx_user_tasks_state_created     ON user_tasks (state, created_at);

-- GIN Indexing for fast containment queries on nested JSONB arrays
CREATE INDEX idx_user_tasks_candidate_groups  ON user_tasks USING GIN (candidate_groups);
CREATE INDEX idx_user_tasks_candidate_users   ON user_tasks USING GIN (candidate_users);

-- Partial index targeting only active tasks to drastically reduce scan sizes
CREATE INDEX idx_user_tasks_pending           ON user_tasks (assignee) 
                                              WHERE state IN ('created','claimed');