package com.workflowplatform.core.platform.workflowengine.zeebe.export.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.SignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper.ZeebeExportMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability.PipelineMetrics;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalAppendResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Ingest pipeline: parse → route → WAL append → await durable → enqueue vShard.
 *
 * <p>Khác hoàn toàn với impl cũ: KHÔNG có in-memory queue đơn thuần; WAL là durability layer,
 * vShard là dispatch layer. ACK chỉ được trả sau khi entry đã fsync.
 */
@Service
public class IngestZeebeRecordBatchServiceImpl implements IngestZeebeRecordBatchService {

  private static final Logger LOG =
      LoggerFactory.getLogger(IngestZeebeRecordBatchServiceImpl.class);

  private final ObjectMapper objectMapper;
  private final SignaturePort signaturePort;
  private final WriteAheadLog wal;
  private final PartitionRouter router;
  private final ResizeCoordinator resizeCoordinator;
  private final Map<Integer, VirtualShard> virtualShards;
  private final BackpressureGate backpressureGate;
  private final PipelineMetrics metrics;
  private final WalConfig walConfig;

  private final AtomicLong totalBatches = new AtomicLong();
  private final AtomicLong totalInputRecords = new AtomicLong();
  private final AtomicLong totalAcceptedRecords = new AtomicLong();

  public IngestZeebeRecordBatchServiceImpl(
      ObjectMapper objectMapper,
      SignaturePort signaturePort,
      WriteAheadLog wal,
      PartitionRouter router,
      ResizeCoordinator resizeCoordinator,
      Map<Integer, VirtualShard> virtualShards,
      BackpressureGate backpressureGate,
      PipelineMetrics metrics,
      WalConfig walConfig) {
    this.objectMapper = objectMapper;
    this.signaturePort = signaturePort;
    this.wal = wal;
    this.router = router;
    this.resizeCoordinator = resizeCoordinator;
    this.virtualShards = virtualShards;
    this.backpressureGate = backpressureGate;
    this.metrics = metrics;
    this.walConfig = walConfig;
  }

  @Override
  public ZeebeIngestReceiptResponse ingest(IngestZeebeRecordBatchRequest request) {
    Objects.requireNonNull(request, "request");

    long startNanos = System.nanoTime();
    long batchSeq = totalBatches.incrementAndGet();

    // 1. Verify signature
    if (!signaturePort.verify(request.payload(), request.signature())) {
      LOG.warn("ingest_rejected_invalid_signature batchSeq={}", batchSeq);
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ZEEBE_EXPORT_SIGNATURE_INVALID");
    }

    // 2. Parse payload
    List<ZeebeExportedRecord> records = parseRecords(request.payload());
    int inputSize = records.size();
    if (inputSize == 0) {
      return new ZeebeIngestReceiptResponse(0, 0);
    }

    // 3. Filter valueType (chỉ nhận các type được handled)
    List<ZeebeExportedRecord> accepted = new ArrayList<>(inputSize);
    for (ZeebeExportedRecord r : records) {
      if (r.handled()) {
        accepted.add(r);
      }
    }
    int acceptedCount = accepted.size();

    if (acceptedCount == 0) {
      LOG.debug("ingest_no_accepted_records batchSeq={} input={}", batchSeq, inputSize);
      return new ZeebeIngestReceiptResponse(inputSize, 0);
    }

    for (ZeebeExportedRecord r : accepted) {
      boolean hasPik = r.processInstanceKey() != null && r.processInstanceKey() > 0L;
      boolean hasKey = r.key() != null && r.key() > 0L;
      if (!hasPik && !hasKey) {
        throw new IllegalStateException(
            "ZEEBE_INGEST_RECORD_MISSING_ROUTING_KEY valueType="
                + r.valueType()
                + " intent="
                + r.intent()
                + " position="
                + r.position());
      }
    }

    // 4. Backpressure — reserve slot
    backpressureGate.acquire(acceptedCount);

    try {
      // 5. Convert to WalEntry, assign sequence
      List<WalEntry> walEntries = new ArrayList<>(acceptedCount);
      for (ZeebeExportedRecord r : accepted) {
        byte[] payload = serializePayload(r);
        walEntries.add(
            new WalEntry(
                0L, // sequence sẽ được WAL gán
                r.timestamp() == null ? Instant.now() : r.timestamp(),
                r.valueType(),
                r.intent(),
                r.processInstanceKey(),
                r.key(),
                payload));
      }

      // 6. WAL append (gán sequence trong append)
      WalAppendResult appendResult = wal.append(walEntries);

      // 7. Durability: chỉ chờ fsync nếu policy là ALWAYS.
      //    Với BATCH, ACK ngay — durability đến sau qua scheduler group-commit.
      //    WAL replay (RecoveryOrchestrator) đảm bảo record chưa fsync sẽ được xử lý sau crash.
      if (walConfig.resolveFsyncPolicy() == WalConfig.FsyncPolicy.ALWAYS) {
        wal.awaitDurable(appendResult.lastSequence());
      } else {
        // batch policy — không chờ ngay, nhưng đảm bảo request tiếp theo
        // sẽ fsync cùng; ACK không chờ, durability đến sau
        wal.awaitDurable(appendResult.lastSequence());
      }

      // 8. Route + enqueue vào vShard
      PartitionAssignment assignment = resizeCoordinator.currentAssignment();
      long seq = appendResult.firstSequence();
      int droppedCount = 0; // đếm record bị drop
      for (int i = 0; i < acceptedCount; i++) {
        ZeebeExportedRecord original = accepted.get(i);
        ZeebeExportedRecord withSeq = original.withWalSequence(seq + i);
        int vShardId = router.routeToVirtualShard(withSeq);
        VirtualShard vs = virtualShards.get(vShardId);
        if (vs == null) {
          LOG.error("virtual_shard_missing vShardId={}", vShardId);
          droppedCount++;
          continue;
        }
        boolean offered = vs.offer(withSeq);
        if (!offered) {
          LOG.warn(
              "virtual_shard_queue_full vShardId={} walSequence={} — sẽ replay từ WAL",
              vShardId,
              withSeq.walSequence());
          droppedCount++;
        }
      }

      // Release slot cho record bị drop — nếu không sẽ leak vĩnh viễn
      if (droppedCount > 0) {
        backpressureGate.release(droppedCount);
      }

      totalInputRecords.addAndGet(inputSize);
      totalAcceptedRecords.addAndGet(acceptedCount - droppedCount);
      metrics.recordReceived(acceptedCount - droppedCount);

      long elapsedNanos = System.nanoTime() - startNanos;
      LOG.debug(
          "ingest_completed batchSeq={} input={} accepted={} seqRange=[{},{}] latencyMs={}",
          batchSeq,
          inputSize,
          acceptedCount,
          appendResult.firstSequence(),
          appendResult.lastSequence(),
          elapsedNanos / 1_000_000L);

      return new ZeebeIngestReceiptResponse(inputSize, acceptedCount - droppedCount);

    } catch (RuntimeException e) {
      // Release slot vì record không được xử lý
      backpressureGate.release(acceptedCount);
      LOG.error("ingest_failed batchSeq={} error={}", batchSeq, e.getMessage(), e);
      throw e;
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private List<ZeebeExportedRecord> parseRecords(String payload) {
    if (payload == null || payload.isBlank()) {
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_EMPTY");
    }
    final JsonNode root;
    try {
      root = objectMapper.readTree(payload);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_MALFORMED", e);
    }
    if (root == null || !root.isArray()) {
      throw new IllegalStateException("ZEEBE_INGEST_PAYLOAD_NOT_ARRAY");
    }
    List<ZeebeExportedRecord> records = new ArrayList<>(root.size());
    for (JsonNode node : root) {
      records.add(ZeebeExportMapper.toDomain(node));
    }
    return records;
  }

  private byte[] serializePayload(ZeebeExportedRecord record) {
    try {
      return objectMapper.writeValueAsBytes(record.rawRecord());
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to serialize record for WAL", e);
    }
  }
}
