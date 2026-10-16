-- Thêm cột virtual_shard_id cho composite key
ALTER TABLE zeebe_export_checkpoints
    ADD COLUMN virtual_shard_id INT NOT NULL DEFAULT 0;

-- Đổi primary key thành composite
ALTER TABLE zeebe_export_checkpoints
    DROP CONSTRAINT zeebe_export_checkpoints_pkey,
    ADD CONSTRAINT zeebe_export_checkpoints_pkey
        PRIMARY KEY (partition_id, virtual_shard_id);

-- Bỏ default sau khi data cũ đã được migrate
ALTER TABLE zeebe_export_checkpoints
    ALTER COLUMN virtual_shard_id DROP DEFAULT;

-- Index phụ để query theo pShard
CREATE INDEX idx_checkpoint_partition
    ON zeebe_export_checkpoints (partition_id);