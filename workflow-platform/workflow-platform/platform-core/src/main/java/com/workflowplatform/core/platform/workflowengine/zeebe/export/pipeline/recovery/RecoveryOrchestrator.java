package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeClusterIdentity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper.ZeebeExportMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecoveryOrchestrator {

  private static final Logger LOG = LoggerFactory.getLogger(RecoveryOrchestrator.class);
  private static final int REPLAY_BATCH_SIZE = 500;

  private final ShardedWriteAheadLog shardedWal;
  private final PShardStateStoreRegistry stateStores;
  private final PartitionConfig partitionConfig;
  private final PartitionRouter router;
  private final Map<Integer, VirtualShard> virtualShards;
  private final ObjectMapper objectMapper;
  private final ZeebeClusterIdentity clusterIdentity;

  @EventListener(ApplicationReadyEvent.class)
  @Order(1)
  public void onApplicationReady() {
    int pCount = partitionConfig.physicalShardCount();
    long totalReplayed = 0L;
    long totalSkipped = 0L;

    for (int p = 0; p < pCount; p++) {
      long walLast = shardedWal.lastAppendedSequenceOf(p);
      long lowestCheckpoint = lowestCheckpointOfShard(p);

      if (walLast <= lowestCheckpoint) continue;

      LOG.info(
          "recovery_shard_start pShard={} walLast={} checkpoint={}", p, walLast, lowestCheckpoint);

      Stats stats = replayShard(p, lowestCheckpoint + 1, walLast);
      totalReplayed += stats.replayed;
      totalSkipped += stats.skipped;

      LOG.info(
          "recovery_shard_done pShard={} replayed={} skipped={}", p, stats.replayed, stats.skipped);
    }

    LOG.info("recovery_completed totalReplayed={} totalSkipped={}", totalReplayed, totalSkipped);
  }

  private long lowestCheckpointOfShard(int pShardId) {
    return stateStores.get(pShardId).allCheckpoints().values().stream()
        .mapToLong(Long::longValue)
        .min()
        .orElse(0L);
  }

  private Stats replayShard(int pShardId, long fromSeq, long toSeq) {
    long replayed = 0L;
    long skipped = 0L;
    long current = fromSeq;

    while (current <= toSeq) {
      List<WalEntry> entries = shardedWal.shardFor(pShardId).readRange(current, REPLAY_BATCH_SIZE);
      if (entries.isEmpty()) break;

      for (WalEntry entry : entries) {
        try {
          ZeebeExportedRecord record = decode(entry);
          if (record == null) {
            skipped++;
            continue;
          }

          int vShardId = router.routeToVirtualShard(record);
          VirtualShard shard = virtualShards.get(vShardId);
          if (shard == null) {
            LOG.error("replay_vshard_missing vShardId={} seq={}", vShardId, entry.sequence());
            skipped++;
            continue;
          }
          if (!shard.offer(record)) {
            Thread.sleep(10L);
            if (!shard.offer(record)) {
              LOG.error("replay_dropped vShardId={} seq={}", vShardId, entry.sequence());
              skipped++;
              continue;
            }
          }
          replayed++;
        } catch (RuntimeException e) {
          LOG.error("replay_entry_failed seq={} error={}", entry.sequence(), e.getMessage(), e);
          skipped++;
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return new Stats(replayed, skipped);
        }
      }
      current = entries.get(entries.size() - 1).sequence() + 1;
    }
    return new Stats(replayed, skipped);
  }

  private ZeebeExportedRecord decode(WalEntry entry) {
    try {
      var node = objectMapper.readTree(entry.payload());
      return ZeebeExportMapper.toDomain(node, entry.sequence(), clusterIdentity.clusterId());
    } catch (Exception e) {
      LOG.warn("replay_decode_failed seq={} error={}", entry.sequence(), e.getMessage());
      return null;
    }
  }

  private record Stats(long replayed, long skipped) {}
}
