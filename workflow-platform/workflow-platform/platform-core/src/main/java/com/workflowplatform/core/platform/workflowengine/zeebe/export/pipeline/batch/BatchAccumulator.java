package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gom record từ các virtual shard thuộc một physical shard thành batch.
 *
 * <p><b>Thuật toán:</b>
 *
 * <ol>
 *   <li>Fast path: drain không block từ tất cả owned vShards.
 *   <li>Nếu rỗng, block trên vShard đầu tiên với timeout {@code lingerMs}.
 *   <li>Khi có ít nhất 1 record, tiếp tục drain cho đến khi đầy batch.
 * </ol>
 *
 * <p><b>Bất biến:</b> thứ tự record trong batch tuân theo thứ tự enqueue trong từng vShard.
 * Cross-vShard interleave là chấp nhận được vì các instance khác nhau không có ràng buộc ordering
 * với nhau.
 */
public final class BatchAccumulator {

  private static final Logger LOG = LoggerFactory.getLogger(BatchAccumulator.class);
  private static final long PER_RECORD_OVERHEAD_BYTES = 128L;

  private final List<VirtualShard> ownedShards;
  private final BatchConfig config;

  public BatchAccumulator(List<VirtualShard> ownedShards, BatchConfig config) {
    this.ownedShards = List.copyOf(Objects.requireNonNull(ownedShards, "ownedShards"));
    this.config = Objects.requireNonNull(config, "config");
  }

  public List<ZeebeExportedRecord> pollBatch(int physicalShardId) throws InterruptedException {
    if (ownedShards.isEmpty()) {
      TimeUnit.MILLISECONDS.sleep(50L);
      return List.of();
    }

    int targetSize = config.size();
    long maxBytes = config.maxBatchBytes();

    List<ZeebeExportedRecord> batch = new ArrayList<>(targetSize);
    long[] bytesCounter = {0L}; // ✅ incremental counter

    // Phase 1: drain all shards without blocking
    for (VirtualShard shard : ownedShards) {
      int before = batch.size();
      shard.drainTo(batch, targetSize - batch.size());
      for (int i = before; i < batch.size(); i++) {
        bytesCounter[0] += estimateBytes(batch.get(i));
      }
      if (batch.size() >= targetSize || bytesCounter[0] >= maxBytes) {
        return batch;
      }
    }

    if (!batch.isEmpty()) {
      lingerDrainIncremental(batch, targetSize, maxBytes, bytesCounter);
      return batch;
    }

    ZeebeExportedRecord first = blockForFirst();
    if (first == null) return List.of();
    batch.add(first);
    bytesCounter[0] += estimateBytes(first);

    for (VirtualShard shard : ownedShards) {
      int before = batch.size();
      shard.drainTo(batch, targetSize - batch.size());
      for (int i = before; i < batch.size(); i++) {
        bytesCounter[0] += estimateBytes(batch.get(i));
      }
      if (batch.size() >= targetSize || bytesCounter[0] >= maxBytes) {
        break;
      }
    }

    return batch;
  }

  private void lingerDrainIncremental(
      List<ZeebeExportedRecord> batch, int targetSize, long maxBytes, long[] bytesCounter) {
    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(config.lingerMs());
    while (System.nanoTime() < deadline) {
      boolean drainedAny = false;
      for (VirtualShard shard : ownedShards) {
        int before = batch.size();
        int n = shard.drainTo(batch, targetSize - batch.size());
        if (n > 0) {
          drainedAny = true;
          for (int i = before; i < batch.size(); i++) {
            bytesCounter[0] += estimateBytes(batch.get(i));
          }
        }
        if (batch.size() >= targetSize || bytesCounter[0] >= maxBytes) {
          return;
        }
      }
      if (!drainedAny) {
        LockSupport.parkNanos(50_000L);
      }
    }
  }

  // Rename + dùng cho 1 record
  private long estimateBytes(ZeebeExportedRecord r) {
    long total = PER_RECORD_OVERHEAD_BYTES;
    if (r.value() != null && !r.value().isMissingNode()) {
      total += (long) r.value().toString().length() * 2L;
    }
    return total;
  }

  private ZeebeExportedRecord blockForFirst() throws InterruptedException {
    long lingerMs = Math.max(1L, config.lingerMs());
    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(lingerMs);
    long perShardMs = Math.max(1L, lingerMs / Math.max(1, ownedShards.size()));

    while (System.nanoTime() < deadline) {
      for (VirtualShard shard : ownedShards) {
        ZeebeExportedRecord r = shard.poll(perShardMs, TimeUnit.MILLISECONDS);
        if (r != null) {
          return r;
        }
        if (System.nanoTime() >= deadline) {
          return null;
        }
      }
    }
    return null;
  }
}
