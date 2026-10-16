package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper.ZeebeExportMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
public class RecoveryOrchestrator {

  private static final Logger LOG = LoggerFactory.getLogger(RecoveryOrchestrator.class);
  private static final int REPLAY_BATCH_SIZE = 500;

  private final WriteAheadLog wal;
  private final CheckpointService checkpointService;
  private final PartitionRouter router;
  private final Map<Integer, VirtualShard> virtualShards;
  private final ObjectMapper objectMapper;

  public RecoveryOrchestrator(
      WriteAheadLog wal,
      CheckpointService checkpointService,
      PartitionRouter router,
      Map<Integer, VirtualShard> virtualShards,
      ObjectMapper objectMapper) {
    this.wal = wal;
    this.checkpointService = checkpointService;
    this.router = router;
    this.virtualShards = virtualShards;
    this.objectMapper = objectMapper;
  }

  @EventListener(ApplicationReadyEvent.class)
  @Order(1)
  public void onApplicationReady() {
    long walLast = wal.lastAppendedSequence();
    long lowestCheckpoint =
        checkpointService.snapshot().values().stream()
            .mapToLong(PartitionCheckpoint::lastWalSequence)
            .min()
            .orElse(0L);

    LOG.info(
        "pipeline_recovery_summary wal_last_sequence={} wal_last_durable={} "
            + "checkpoint_parts={} lowest_checkpoint={}",
        walLast,
        wal.lastDurableSequence(),
        checkpointService.snapshot().size(),
        lowestCheckpoint);

    if (walLast <= lowestCheckpoint) {
      LOG.info("pipeline_recovery_no_replay_needed");
      return;
    }

    replayFrom(lowestCheckpoint + 1, walLast);
  }

  private void replayFrom(long fromSequence, long toSequence) {
    LOG.info("pipeline_recovery_replay_started from={} to={}", fromSequence, toSequence);

    long current = fromSequence;
    long totalReplayed = 0L;
    long totalSkipped = 0L;

    while (current <= toSequence) {
      List<WalEntry> entries = wal.readRange(current, REPLAY_BATCH_SIZE);
      if (entries.isEmpty()) break;

      for (WalEntry entry : entries) {
        try {
          ZeebeExportedRecord record = decode(entry);
          if (record == null) {
            totalSkipped++;
            continue;
          }
          int vShardId = router.routeToVirtualShard(record);
          VirtualShard shard = virtualShards.get(vShardId);
          if (shard == null) {
            LOG.error("replay_vshard_missing vShardId={} seq={}", vShardId, entry.sequence());
            totalSkipped++;
            continue;
          }
          if (!shard.offer(record)) {
            Thread.sleep(10L);
            if (!shard.offer(record)) {
              LOG.error("replay_dropped vShardId={} seq={}", vShardId, entry.sequence());
              totalSkipped++;
              continue;
            }
          }
          totalReplayed++;
        } catch (RuntimeException e) {
          LOG.error("replay_entry_failed seq={} error={}", entry.sequence(), e.getMessage(), e);
          totalSkipped++;
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return;
        }
      }
      current = entries.get(entries.size() - 1).sequence() + 1;
    }

    LOG.info(
        "pipeline_recovery_replay_completed replayed={} skipped={} range=[{},{}]",
        totalReplayed,
        totalSkipped,
        fromSequence,
        toSequence);
  }

  private ZeebeExportedRecord decode(WalEntry entry) {
    try {
      var node = objectMapper.readTree(entry.payload());
      return ZeebeExportMapper.toDomain(node, entry.sequence());
    } catch (Exception e) {
      LOG.warn("replay_decode_failed seq={} error={}", entry.sequence(), e.getMessage());
      return null;
    }
  }
}
