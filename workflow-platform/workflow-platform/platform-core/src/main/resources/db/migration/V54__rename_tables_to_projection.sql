-- ============================================================
-- V54: Đại cải cách Zeebe Export Pipeline
-- ============================================================
-- (formerly V55; renumbered to V54 after V53__phase3b_cleanup removal)
--
-- 1. Rename các bảng read model sang hậu tố `_projection` để phản ánh
--    đúng vai trò: chúng được ghi bởi ProjectionWorker từ RocksDB,
--    không nằm trong write path của command.
-- 2. Drop bảng legacy `jobs` (đã được thay bởi `job_projection` ở V53).
-- 3. Bổ sung `environment_id` cho `incident_projection` — bảng `incidents`
--    gốc (V6) chưa bao giờ có cột này; ProjectionWriter và index
--    idx_ip_env_status đều cần.
-- 4. Thêm index tối ưu UPSERT cho ProjectionWriter.
-- ============================================================

-- ------------------------------------------------------------
-- 1. Rename read-model tables
-- ------------------------------------------------------------
ALTER TABLE process_instances           RENAME TO process_instance_projection;
ALTER TABLE process_instance_elements   RENAME TO element_instance_projection;
ALTER TABLE process_instance_variables  RENAME TO variable_projection;
ALTER TABLE incidents                   RENAME TO incident_projection;
ALTER TABLE user_tasks                  RENAME TO user_task_projection;
ALTER TABLE incident_projection DROP CONSTRAINT IF EXISTS incidents_job_id_fkey;
DROP TABLE IF EXISTS jobs CASCADE;
ALTER TABLE incident_projection DROP COLUMN IF EXISTS job_id;
ALTER TABLE incident_projection ADD COLUMN IF NOT EXISTS environment_id UUID;

UPDATE incident_projection i
SET environment_id = pi.environment_id
FROM process_instance_projection pi
WHERE pi.id = i.process_instance_id
  AND i.environment_id IS NULL;

-- ------------------------------------------------------------
-- 4. Index bổ sung cho ProjectionWriter UPSERT (ngoài PK)
-- ------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_pip_env_status
    ON process_instance_projection (environment_id, status);

CREATE INDEX IF NOT EXISTS idx_eip_pi_status
    ON element_instance_projection (process_instance_id, state);

CREATE INDEX IF NOT EXISTS idx_vp_pi
    ON variable_projection (process_instance_id);

CREATE INDEX IF NOT EXISTS idx_ip_env_status
    ON incident_projection (environment_id, status);

CREATE INDEX IF NOT EXISTS idx_utp_env_state
    ON user_task_projection (environment_id, state);

-- ------------------------------------------------------------
-- 5. Comments đánh dấu semantics
-- ------------------------------------------------------------
COMMENT ON TABLE process_instance_projection IS 'Read model for process instance, projected from RocksDB (Phase 3+)';
COMMENT ON TABLE element_instance_projection IS 'Read model for element instance, projected from RocksDB (Phase 3+)';
COMMENT ON TABLE variable_projection          IS 'Read model for process variable, projected from RocksDB (Phase 3+)';
COMMENT ON TABLE incident_projection          IS 'Read model for incident, projected from RocksDB (Phase 3+)';
COMMENT ON TABLE user_task_projection         IS 'Read model for user task, projected from RocksDB (Phase 3+)';