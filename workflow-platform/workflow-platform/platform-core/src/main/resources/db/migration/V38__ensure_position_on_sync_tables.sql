-- Idempotent: chỉ ADD nếu chưa có
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name='process_instance_elements' AND column_name='position') THEN
        ALTER TABLE process_instance_elements ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name='process_instance_variables' AND column_name='position') THEN
        ALTER TABLE process_instance_variables ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name='jobs' AND column_name='position') THEN
        ALTER TABLE jobs ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name='incidents' AND column_name='position') THEN
        ALTER TABLE incidents ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name='user_tasks' AND column_name='position') THEN
        ALTER TABLE user_tasks ADD COLUMN position BIGINT NOT NULL DEFAULT 0;
    END IF;
END $$;