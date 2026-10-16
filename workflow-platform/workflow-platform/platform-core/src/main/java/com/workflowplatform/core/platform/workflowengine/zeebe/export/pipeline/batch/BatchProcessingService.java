package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.HandlerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability.PipelineMetrics;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.CheckpointService;
import com.workflowplatform.core.shared.port.UnitOfWorkPort;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Xử lý một batch record với đảm bảo effectively-once.
 *
 * <p><b>Chiến lược:</b>
 *
 * <ol>
 *   <li>Batch dedup check — 1 MGET tới Redis.
 *   <li>Filter ra những record chưa xử lý.
 *   <li>Xử lý TỪNG record riêng biệt — 1 record fail không kéo cả batch.
 *   <li>Checkpoint advance per-vShard (không phải per-batch).
 *   <li>Mark dedup SAU khi apply thành công.
 * </ol>
 *
 * <p><b>Idempotency:</b> apply của handler PHẢI idempotent ở tầng DB (upsert theo unique key).
 * Dedup chỉ là optimization — không phải barrier correctness.
 */
@Service
public class BatchProcessingService {

  private static final Logger LOG = LoggerFactory.getLogger(BatchProcessingService.class);

  private final DedupPort dedupPort;
  private final DeadLetterPort deadLetterPort;
  private final HandlerRegistry handlerRegistry;
  private final CheckpointService checkpointService;
  private final UnitOfWorkPort unitOfWork;
  private final PipelineMetrics metrics;
  private final PartitionRouter router; // ✅ NEW — fix lỗi 2

  public BatchProcessingService(
      DedupPort dedupPort,
      DeadLetterPort deadLetterPort,
      HandlerRegistry handlerRegistry,
      CheckpointService checkpointService,
      UnitOfWorkPort unitOfWork,
      PipelineMetrics metrics,
      PartitionRouter router) {
    this.dedupPort = Objects.requireNonNull(dedupPort, "dedupPort");
    this.deadLetterPort = Objects.requireNonNull(deadLetterPort, "deadLetterPort");
    this.handlerRegistry = Objects.requireNonNull(handlerRegistry, "handlerRegistry");
    this.checkpointService = Objects.requireNonNull(checkpointService, "checkpointService");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.metrics = Objects.requireNonNull(metrics, "metrics");
    this.router = Objects.requireNonNull(router, "router");
  }

  // ============================================================
  // PUBLIC
  // ============================================================

  public void processBatch(int physicalShardId, List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;

    long startNanos = System.nanoTime();
    int failureCount = 0;

    try {
      // 1. Loại COMMAND / COMMAND_REJECTION
      List<ZeebeExportedRecord> eventRecords =
          records.stream()
              .filter(Objects::nonNull)
              .filter(r -> !r.commandLike())
              .collect(Collectors.toList());

      if (eventRecords.isEmpty()) {
        advanceCheckpointPerVShard(physicalShardId, records);
        metrics.recordBatchSkipped(records.size());
        return;
      }

      // 2. Batch dedup check
      List<String> dedupKeys =
          records.stream()
              .filter(Objects::nonNull)
              .map(ZeebeExportedRecord::dedupKey)
              .collect(Collectors.toList());
      Set<String> alreadyProcessed = dedupPort.filterAlreadyProcessed(dedupKeys);

      List<ZeebeExportedRecord> fresh =
          records.stream()
              .filter(Objects::nonNull)
              .filter(r -> !alreadyProcessed.contains(r.dedupKey()))
              .collect(Collectors.toList());

      if (fresh.isEmpty()) {
        advanceCheckpointPerVShard(physicalShardId, records);
        metrics.recordBatchSkipped(records.size());
        return;
      }

      // 3. Xử lý từng record riêng biệt
      List<ZeebeExportedRecord> succeeded = new ArrayList<>(fresh.size());
      for (ZeebeExportedRecord record : fresh) {
        try {
          unitOfWork.execute(
              () -> {
                Optional<ZeebeExportRecordHandler> handler = handlerRegistry.find(record);
                if (handler.isEmpty()) {
                  throw new IllegalStateException("No handler for valueType=" + record.valueType());
                }
                handler.get().handle(record);
              });
          succeeded.add(record);
        } catch (RuntimeException e) {
          failureCount++;
          LOG.error(
              "record_processing_failed partition={} seq={} valueType={} intent={} error={}",
              physicalShardId,
              record.walSequence(),
              record.valueType(),
              record.intent(),
              e.getMessage(),
              e);
          try {
            deadLetterPort.record(record, "handler_failed:" + record.valueType(), e);
          } catch (RuntimeException dlqEx) {
            LOG.error(
                "dead_letter_write_failed seq={} error={}",
                record.walSequence(),
                dlqEx.getMessage());
          }
          // KHÔNG throw — tiếp tục record kế tiếp
        }
      }

      // 4. ✅ Checkpoint advance per-vShard cho những record thành công
      if (!succeeded.isEmpty()) {
        advanceCheckpointPerVShard(physicalShardId, succeeded);
        dedupPort.markProcessedBatch(succeeded);
      }

      long elapsedNanos = System.nanoTime() - startNanos;
      metrics.recordBatchCompleted(records.size(), succeeded.size(), elapsedNanos);

      if (failureCount > 0) {
        LOG.warn(
            "batch_processed_with_failures partition={} total={} succeeded={} failed={} "
                + "latencyMs={}",
            physicalShardId,
            records.size(),
            succeeded.size(),
            failureCount,
            elapsedNanos / 1_000_000L);
      } else {
        LOG.debug(
            "batch_processed partition={} total={} fresh={} latencyMs={}",
            physicalShardId,
            records.size(),
            fresh.size(),
            elapsedNanos / 1_000_000L);
      }

    } catch (RuntimeException e) {
      metrics.recordBatchFailed(records.size());
      LOG.error(
          "batch_processing_failed partition={} recordCount={} error={}",
          physicalShardId,
          records.size(),
          e.getMessage(),
          e);
      throw e;
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  /**
   * Advance checkpoint per (pShard, vShard). Mỗi vShard chỉ advance tới sequence lớn nhất mà nó đã
   * xử lý thành công — không lùi.
   */
  private void advanceCheckpointPerVShard(int pShardId, List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;

    // Group theo vShard — key = vShardId, value = max sequence đã xử lý cho vShard đó
    Map<Integer, Long> maxSeqByVShard = new HashMap<>();
    for (ZeebeExportedRecord r : records) {
      if (r == null) continue;
      int vShardId = router.routeToVirtualShard(r);
      maxSeqByVShard.merge(vShardId, r.walSequence(), Math::max);
    }

    maxSeqByVShard.forEach(
        (vShardId, maxSeq) -> {
          try {
            checkpointService.advance(pShardId, vShardId, maxSeq);
          } catch (RuntimeException e) {
            LOG.error(
                "checkpoint_advance_failed pShard={} vShard={} seq={} error={}",
                pShardId,
                vShardId,
                maxSeq,
                e.getMessage(),
                e);
          }
        });
  }
}
