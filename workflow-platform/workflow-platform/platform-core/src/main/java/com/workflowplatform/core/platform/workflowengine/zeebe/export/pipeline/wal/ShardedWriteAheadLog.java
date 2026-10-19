package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WAL phân mảnh theo pShard — mỗi pShard có MmapWriteAheadLog riêng. Loại bỏ hoàn toàn append lock
 * contention giữa các pShard.
 *
 * <p>Ingest path KHÔNG dùng interface WriteAheadLog chung chung — phải gọi {@link #shardFor(int)}
 * để lấy đúng shard.
 */
public final class ShardedWriteAheadLog implements WriteAheadLog {

  private static final Logger LOG = LoggerFactory.getLogger(ShardedWriteAheadLog.class);

  private final Map<Integer, FileChannelWriteAheadLog> shards;

  public ShardedWriteAheadLog(Map<Integer, FileChannelWriteAheadLog> shards) {
    this.shards = Map.copyOf(shards);
    LOG.info("sharded_wal_initialized shardCount={}", shards.size());
  }

  public FileChannelWriteAheadLog shardFor(int pShardId) {
    FileChannelWriteAheadLog s = shards.get(pShardId);
    if (s == null) throw new IllegalArgumentException("No WAL shard for pShard " + pShardId);
    return s;
  }

  public int shardCount() {
    return shards.size();
  }

  @Override
  public WalAppendResult append(List<WalEntry> entries) {
    throw new UnsupportedOperationException("Use shardFor(pShardId).append()");
  }

  /**
   * Chờ mỗi shard durable tới {@code lastAppendedSequence} của chính nó.
   *
   * <p>Sequence là cục bộ trong từng shard — không có sequence toàn cục.
   */
  @Override
  public void awaitDurable(long sequence) {
    for (FileChannelWriteAheadLog shard : shards.values()) {
      shard.awaitDurable(shard.lastAppendedSequence());
    }
  }

  /** Đọc entry theo sequence từ shard 0 (fallback). Recovery phải dùng {@link #shardFor(int)}. */
  @Override
  public WalEntry read(long sequence) {
    return shardFor(0).read(sequence);
  }

  /** Đọc range từ shard 0 (fallback). Recovery phải dùng {@link #shardFor(int)}. */
  @Override
  public List<WalEntry> readRange(long from, int max) {
    return shardFor(0).readRange(from, max);
  }

  public long lastAppendedSequenceOf(int pShardId) {
    return shardFor(pShardId).lastAppendedSequence();
  }

  public long lastDurableSequenceOf(int pShardId) {
    return shardFor(pShardId).lastDurableSequence();
  }

  public java.util.Set<Integer> shardIds() {
    return shards.keySet();
  }

  @Override
  public long lastAppendedSequence() {
    return shards.values().stream()
        .mapToLong(FileChannelWriteAheadLog::lastAppendedSequence)
        .max()
        .orElse(0L);
  }

  @Override
  public long lastDurableSequence() {
    return shards.values().stream()
        .mapToLong(FileChannelWriteAheadLog::lastDurableSequence)
        .max()
        .orElse(0L);
  }

  @Override
  public Instant lastActivityAt() {
    return shards.values().stream()
        .map(FileChannelWriteAheadLog::lastActivityAt)
        .max(Instant::compareTo)
        .orElse(Instant.EPOCH);
  }

  @Override
  public void close() {
    shards.values().forEach(FileChannelWriteAheadLog::close);
  }
}
