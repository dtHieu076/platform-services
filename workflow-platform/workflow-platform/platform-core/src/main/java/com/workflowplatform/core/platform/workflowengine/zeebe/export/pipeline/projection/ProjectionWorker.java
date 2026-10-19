package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drain projection-pending entries từ CF PROJECTION_PENDING của RocksDB và UPSERT vào PostgreSQL.
 *
 * <p>Durable: nếu crash giữa chừng, entry vẫn nằm trong CF, lần chạy sau tiếp tục. Idempotent:
 * UPSERT theo zeebeKey.
 */
@Component
@RequiredArgsConstructor
public class ProjectionWorker {

  private static final Logger LOG = LoggerFactory.getLogger(ProjectionWorker.class);
  private static final int MAX_PER_SHARD = 1000;

  private final ProjectionOutboxRegistry outbox;
  private final ProjectionWriter writer;

  @Scheduled(fixedDelayString = "${platform.zeebe-export.projection.poll-interval-ms:500}")
  public void drainAndProject() {
    List<ProjectionOutboxRegistry.ShardEntries> shards = outbox.drainAll(MAX_PER_SHARD);
    if (shards.isEmpty()) {
      // M32 — chỉ log khi còn tồn
      long pending = outbox.totalPendingAcrossShards();
      if (pending > 0) {
        LOG.info("projection_lag pendingAcrossShards={}", pending);
      }
      return;
    }

    // M29 — drain summary
    int totalEntries = shards.stream().mapToInt(s -> s.entries().size()).sum();
    if (LOG.isDebugEnabled()) {
      Map<Integer, Integer> perShard = new HashMap<>();
      for (var s : shards) perShard.put(s.pShardId(), s.entries().size());
      LOG.debug("projection_drained totalPending={} perShard={}", totalEntries, perShard);
    }

    long cycleStart = System.nanoTime();
    int totalSuccess = 0;
    int totalFailed = 0;

    for (var shard : shards) {
      int pShardId = shard.pShardId();
      var entries = shard.entries();
      long batchStart = System.nanoTime();

      try {
        writer.writeBatch(pShardId, entries);
        outbox.markProjected(pShardId, entries);
        totalSuccess += entries.size();
        long batchMs = (System.nanoTime() - batchStart) / 1_000_000L;

        // M31 — projection batch success
        if (LOG.isDebugEnabled()) {
          LOG.debug(
              "projection_batch pShard={} count={} success={} failed=0 durationMs={}",
              pShardId,
              entries.size(),
              entries.size(),
              batchMs);
        }
      } catch (RuntimeException ex) {
        totalFailed += entries.size();
        outbox.markFailed(entries.size());
        LOG.error(
            "projection_batch pShard={} count={} success=0 failed={} error={}",
            pShardId,
            entries.size(),
            entries.size(),
            ex.getMessage(),
            ex);
      }
    }

    // M32 — lag metric cuối chu kỳ
    long pending = outbox.totalPendingAcrossShards();
    long cycleMs = (System.nanoTime() - cycleStart) / 1_000_000L;
    if (pending > 0 || totalFailed > 0) {
      LOG.info(
          "projection_lag pendingAcrossShards={} cycleSuccess={} cycleFailed={} cycleMs={}",
          pending,
          totalSuccess,
          totalFailed,
          cycleMs);
    }
  }

  public long totalPending() {
    return outbox.totalPendingAcrossShards();
  }

  public long totalProjected() {
    return outbox.totalProjected();
  }

  public long totalFailed() {
    return outbox.totalFailed();
  }
}
