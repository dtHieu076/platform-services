-- TopicConfigJpaEntity extends BaseEntity, which requires created_at and updated_at.
-- updated_at already exists; created_at is added and backfilled deterministically.
ALTER TABLE topic_configs
    ADD COLUMN created_at TIMESTAMPTZ;

UPDATE topic_configs
SET created_at = updated_at
WHERE created_at IS NULL;

ALTER TABLE topic_configs
    ALTER COLUMN created_at SET DEFAULT now(),
    ALTER COLUMN created_at SET NOT NULL;
