-- ============================================================
-- V51: Zeebe Export Pipeline — Checkpoints + Dead Letters
-- ============================================================
--
-- Thay thế cơ chế in-memory queue bằng WAL + checkpoint + dead letter
-- table. Đây là nền tảng cho durability, recovery, và observability.

-- ============================================================
-- 1. Bảng checkpoint per physical shard
-- ============================================================
CREATE TABLE zeebe_export_checkpoints (
    partition_id          INTEGER       PRIMARY KEY,
    last_wal_sequence     BIGINT        NOT NULL DEFAULT 0,
    last_processed_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    consumer_instance_id  VARCHAR(255)  NOT NULL,
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT chk_ze_ckpt_sequence CHECK (last_wal_sequence >= 0)
);

-- Không cần index vì partition_id là PK. Số partition nhỏ (< 100).

COMMENT ON TABLE zeebe_export_checkpoints IS
    'Per-partition checkpoint cho Zeebe Export Pipeline. Mỗi physical shard có 1 row.';
COMMENT ON COLUMN zeebe_export_checkpoints.last_wal_sequence IS
    'WAL sequence cuối cùng đã được apply + commit thành công.';

-- ============================================================
-- 2. Bảng dead letters
-- ============================================================
CREATE TABLE zeebe_export_dead_letters (
    id                    UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    wal_sequence          BIGINT        NOT NULL,
    value_type            VARCHAR(50)   NOT NULL,
    intent                VARCHAR(50),
    record_key            BIGINT,
    process_instance_key  BIGINT,
    payload               JSONB         NOT NULL,
    reason                TEXT          NOT NULL,
    error_class           VARCHAR(255),
    error_message         TEXT,
    failed_at             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    retry_count           INTEGER       NOT NULL DEFAULT 0,
    resolved_at           TIMESTAMPTZ
);

CREATE INDEX idx_zedl_failed_at
    ON zeebe_export_dead_letters (failed_at DESC)
    WHERE resolved_at IS NULL;

CREATE INDEX idx_zedl_value_type
    ON zeebe_export_dead_letters (value_type, failed_at DESC);

CREATE INDEX idx_zedl_sequence
    ON zeebe_export_dead_letters (wal_sequence);

COMMENT ON TABLE zeebe_export_dead_letters IS
    'Record không xử lý được — persist để có thể replay sau khi fix.';

-- ============================================================
-- 3. Drop bảng cũ không còn dùng (nếu tồn tại)
-- ============================================================
-- Không có bảng cũ cần drop vì pipeline cũ dùng in-memory queue.