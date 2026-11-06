package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.coalesce;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.config.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Quản lý một CoalescingWalAppender cho mỗi pShard. Nhờ đó, mỗi pShard có queue coalesce riêng —
 * không cạnh tranh.
 */
@Component
public class CoalescerRegistry {

  private static final Logger LOG = LoggerFactory.getLogger(CoalescerRegistry.class);

  private final Map<Integer, CoalescingWalAppender> coalescers = new ConcurrentHashMap<>();

  public CoalescerRegistry(
      ShardedWriteAheadLog shardedWal, WalConfig config, PartitionConfig partitionConfig) {

    int pCount = partitionConfig.physicalShardCount();
    for (int p = 0; p < pCount; p++) {
      CoalescingWalAppender appender =
          new CoalescingWalAppender(
              shardedWal.shardFor(p),
              config.coalesceQueueCapacity(),
              config.coalesceMaxBatch(),
              config.coalesceWindowMicros());
      appender.start();
      coalescers.put(p, appender);
    }
    LOG.info("coalescer_registry_initialized pShardCount={}", pCount);
  }

  public CoalescingWalAppender get(int pShardId) {
    CoalescingWalAppender c = coalescers.get(pShardId);
    if (c == null) throw new IllegalArgumentException("No coalescer for pShard " + pShardId);
    return c;
  }

  @PreDestroy
  void stop() {
    // Stop theo thứ tự — drain trước, rồi mới stop WAL.
    coalescers.values().forEach(CoalescingWalAppender::stop);
    LOG.info("coalescer_registry_stopped count={}", coalescers.size());
    coalescers.clear();
  }
}
