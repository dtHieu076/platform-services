DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'process_instance_variables'
          AND column_name = 'current_value'
    ) THEN
        ALTER TABLE process_instance_variables
            DROP COLUMN current_value;
    END IF;
END
$$;
