-- ============================================================
-- PHASE 3B — Cleanup + mở rộng job_projection
-- ============================================================

-- 1. Xóa bảng legacy
DROP TABLE IF EXISTS job CASCADE;
DROP TABLE IF EXISTS zeebe_export_checkpoints CASCADE;

-- 2. Job projection — read model cho module job
--    Phải chứa ĐỦ field mà JobDetailResponse/JobListItemResponse cần.
--    Field nào không có từ Zeebe event → nullable, các worker khác UPDATE sau.
CREATE TABLE IF NOT EXISTS job_projection (
  zeebe_key                BIGINT PRIMARY KEY,
  intent                   VARCHAR(50),

  -- Status
  status                   VARCHAR(30) NOT NULL,

  -- Worker
  worker                   VARCHAR(255),
  worker_instance_id       VARCHAR(255),
  locked_by_service_id     UUID,
  locked_by_service_name   VARCHAR(255),
  lock_expiry_time         TIMESTAMPTZ,

  -- Retries
  retries                  INTEGER NOT NULL DEFAULT 0,
  retry_count              INTEGER NOT NULL DEFAULT 0,
  retry_remaining          INTEGER,

  -- Errors
  error_code               VARCHAR(100),
  error_message            TEXT,
  error_details            TEXT,

  -- Process context
  process_instance_key     BIGINT,
  process_instance_id      UUID,
  process_key              VARCHAR(64),
  business_key             VARCHAR(255),
  process_definition_id    UUID,

  -- Element
  element_instance_key     BIGINT,
  element_id               VARCHAR(255),
  element_name             VARCHAR(255),

  -- Topic
  topic_id                 UUID,
  topic_name               VARCHAR(255),

  -- BPMN
  bpmn_process_id          VARCHAR(255),

  -- Timing
  created_at               TIMESTAMPTZ,
  activated_at             TIMESTAMPTZ,
  completed_at             TIMESTAMPTZ,
  failed_at                TIMESTAMPTZ,
  canceled_at              TIMESTAMPTZ,
  processing_duration_ms   INTEGER,

  -- Payload
  variables                JSONB,

  -- Metadata
  environment_id           UUID NOT NULL,
  updated_at               TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_job_proj_env_status
  ON job_projection(environment_id, status);
CREATE INDEX IF NOT EXISTS idx_job_proj_env_created
  ON job_projection(environment_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_job_proj_pi
  ON job_projection(process_instance_key);
CREATE INDEX IF NOT EXISTS idx_job_proj_topic
  ON job_projection(topic_name);
CREATE INDEX IF NOT EXISTS idx_job_proj_locked_service
  ON job_projection(locked_by_service_id);
CREATE INDEX IF NOT EXISTS idx_job_proj_completed
  ON job_projection(completed_at DESC) WHERE status = 'failed';

COMMENT ON TABLE job_projection IS 'Read model for JOB, projected from RocksDB (Phase 3+)';