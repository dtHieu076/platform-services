package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl;

import java.time.Instant;
import java.util.Set;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ShardedWriteAheadLog implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(ShardedWriteAheadLog.class);

    private final Map<Integer, FileChannelWriteAheadLog> shards;

    public ShardedWriteAheadLog(Map<Integer, FileChannelWriteAheadLog> shards) {
        this.shards = Map.copyOf(shards);
        LOG.info("sharded_wal_initialized shardCount={}", shards.size());
    }

    // ============================================================
    // PER-SHARD ACCESS
    // ============================================================

    /**
     * WAL của pShard cụ thể — dùng cho ingest path (append) và recovery (read theo shard).
     *
     * @throws IllegalArgumentException nếu {@code pShardId} không tồn tại
     */
    public FileChannelWriteAheadLog shardFor(int pShardId) {
        FileChannelWriteAheadLog s = shards.get(pShardId);
        if (s == null) {
            throw new IllegalArgumentException("No WAL shard for pShard " + pShardId);
        }
        return s;
    }

    public int shardCount() {
        return shards.size();
    }

    public Set<Integer> shardIds() {
        return shards.keySet();
    }

    /** Sequence append cuối cùng của pShard cụ thể. */
    public long lastAppendedSequenceOf(int pShardId) {
        return shardFor(pShardId).lastAppendedSequence();
    }

    /** Sequence durable cuối cùng của pShard cụ thể. */
    public long lastDurableSequenceOf(int pShardId) {
        return shardFor(pShardId).lastDurableSequence();
    }

    // ============================================================
    // AGGREGATE (ACROSS SHARDS)
    // ============================================================

    /**
     * Chờ TẤT CẢ shard durable tới {@code lastAppendedSequence} của chính nó.
     *
     * <p>Không có khái niệm "sequence toàn cục" — mỗi shard đánh số độc lập. Method này tương
     * đương "flush all shards".
     *
     * <p>Dùng bởi {@code PipelineShutdownHook} trước khi close toàn bộ pipeline.
     */
    public void awaitAllDurable() {
        for (FileChannelWriteAheadLog shard : shards.values()) {
            shard.awaitDurable(shard.lastAppendedSequence());
        }
    }

    /** Max {@code lastAppendedSequence} trên tất cả shard. */
    public long maxLastAppendedSequence() {
        return shards.values().stream()
                .mapToLong(FileChannelWriteAheadLog::lastAppendedSequence)
                .max()
                .orElse(0L);
    }

    /** Max {@code lastDurableSequence} trên tất cả shard. */
    public long maxLastDurableSequence() {
        return shards.values().stream()
                .mapToLong(FileChannelWriteAheadLog::lastDurableSequence)
                .max()
                .orElse(0L);
    }

    /** Hoạt động gần nhất trên toàn bộ shard. */
    public Instant lastActivityAt() {
        return shards.values().stream()
                .map(FileChannelWriteAheadLog::lastActivityAt)
                .max(Instant::compareTo)
                .orElse(Instant.EPOCH);
    }

    // ============================================================
    // LIFECYCLE
    // ============================================================

    /** Đóng lần lượt tất cả shard WAL. Gọi từ {@code PipelineShutdownHook} hoặc Spring destroy. */
    @Override
    public void close() {
        shards.values().forEach(FileChannelWriteAheadLog::close);
    }
}