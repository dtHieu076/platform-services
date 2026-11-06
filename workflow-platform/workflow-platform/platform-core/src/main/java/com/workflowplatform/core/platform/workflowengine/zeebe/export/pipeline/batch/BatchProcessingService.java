package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability.PipelineMetrics;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionPendingEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelineOutboxBuilder;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.ReducerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.StoreWriteLock;
import com.workflowplatform.core.processinstance.pipeline.ProcessInstanceState;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.rocksdb.RocksDBException;
import org.rocksdb.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Batch processing — RocksDB-only.
 *
 * <p><b>Consistency model:</b> batch-level atomicity. Nếu bất kỳ record nào reduce fail, toàn bộ
 * {@link WriteBatch} bị discard (không commit) + state cache bị invalidate. Record lỗi được đẩy
 * sang dead-letter để admin replay thủ công. Checkpoint KHÔNG advance → record sẽ được replay từ
 * WAL khi restart.
 *
 * <p><b>Trade-off:</b> correctness &gt; throughput. Một record lỗi (poison pill) chặn cả batch —
 * chấp nhận được vì dead-letter đã ghi nhận để xử lý. Two-phase reducer (validate → apply) là
 * future work.
 */
@Service
@RequiredArgsConstructor
public class BatchProcessingService {

    private static final Logger LOG = LoggerFactory.getLogger(BatchProcessingService.class);
    private static final long SLOW_COMMIT_MS = 20L;

    private final DedupPort dedupPort;
    private final DeadLetterPort deadLetterPort;
    private final ReducerRegistry reducerRegistry;
    private final PShardStateStoreRegistry stateStores;
    private final PipelineMetrics metrics;
    private final PartitionRouter router;
    private final StoreWriteLock writeLock;
    private final TimelineOutboxBuilder timelineOutboxBuilder;

    // ============================================================
    // PUBLIC
    // ============================================================

    public void processBatch(
            int physicalShardId, List<ZeebeExportedRecord> records, Map<Long, Integer> sequenceToVShard) {

        if (records == null || records.isEmpty())
            return;

        long lockStartNanos = System.nanoTime();
        var lock = writeLock.forShard(physicalShardId);
        lock.lock();
        long lockWaitMs = (System.nanoTime() - lockStartNanos) / 1_000_000L;

        try {
            if (lockWaitMs > 5) {
                LOG.warn("batch_lock_acquired pShard={} waitMs={}", physicalShardId, lockWaitMs);
            } else if (LOG.isDebugEnabled()) {
                LOG.debug("batch_lock_acquired pShard={} waitMs={}", physicalShardId, lockWaitMs);
            }
            doProcessBatch(physicalShardId, records, sequenceToVShard);
        } finally {
            lock.unlock();
        }
    }

    private void doProcessBatch(
            int physicalShardId, List<ZeebeExportedRecord> records, Map<Long, Integer> sequenceToVShard) {
        long startNanos = System.nanoTime();

        // ---- 1. Loại COMMAND / COMMAND_REJECTION ----
        List<ZeebeExportedRecord> eventRecords = records.stream()
                .filter(Objects::nonNull)
                .filter(r -> !r.commandLike())
                .collect(Collectors.toList());

        // ---- 2. Dedup check trên event records ----
        Set<String> alreadyProcessed = Set.of();
        if (!eventRecords.isEmpty()) {
            List<String> dedupKeys = eventRecords.stream().map(ZeebeExportedRecord::dedupKey)
                    .collect(Collectors.toList());
            long dedupStart = System.nanoTime();
            alreadyProcessed = metrics.timeDedupCheck(() -> dedupPort.filterAlreadyProcessed(dedupKeys));
            long dedupMs = (System.nanoTime() - dedupStart) / 1_000_000L;
            int deduped = alreadyProcessed.size();
            int freshCount = eventRecords.size() - deduped;
            LOG.debug(
                    "batch_dedup pShard={} total={} fresh={} deduped={} dedupMs={}",
                    physicalShardId,
                    eventRecords.size(),
                    freshCount,
                    deduped,
                    dedupMs);
        }

        // ---- 3. Phân loại: fresh cần reduce, còn lại chỉ advance checkpoint ----
        List<ZeebeExportedRecord> fresh = new ArrayList<>(eventRecords.size());
        Set<Long> checkpointableSeqs = new HashSet<>(records.size());

        for (ZeebeExportedRecord r : records) {
            if (r == null)
                continue;
            if (r.commandLike() || alreadyProcessed.contains(r.dedupKey())) {
                checkpointableSeqs.add(r.walSequence());
            } else {
                fresh.add(r);
            }
        }

        // ---- 3b. Sort theo priority ----
        // PROCESS_INSTANCE(bpmnType=PROCESS) phải chạy TRƯỚC VARIABLE/JOB/INCIDENT/USER_TASK
        // vì các reducer đó lookup ProcessInstanceState và silent-skip khi null.
        // Sort stable giữ ordering per-vShard.
        fresh.sort(Comparator.comparingInt(BatchProcessingService::reducerPriority));
        if (LOG.isTraceEnabled()) {
            int p0 = 0, p1 = 0, p2 = 0;
            for (ZeebeExportedRecord r : fresh) {
                int p = reducerPriority(r);
                if (p == 0)
                    p0++;
                else if (p == 1)
                    p1++;
                else
                    p2++;
            }
            LOG.trace(
                    "batch_sorted pShard={} priority0={} priority1={} priority2={}",
                    physicalShardId,
                    p0,
                    p1,
                    p2);
        }

        // ---- 4. Reduce fresh records vào WriteBatch ----
        List<ZeebeExportedRecord> succeeded = new ArrayList<>(fresh.size());
        PShardStateStore store = stateStores.get(physicalShardId);

        try (WriteBatch batch = store.newBatch()) {
            long reduceStartNanos = System.nanoTime();

            // 4a. Reduce từng record — FAIL-FAST: throw để discard cả batch
            for (ZeebeExportedRecord record : fresh) {
                try {
                    metrics.timeHandlerApply(
                            () -> {
                                reducerRegistry
                                        .find(record)
                                        .orElseThrow(
                                                () -> new IllegalStateException(
                                                        "No reducer for valueType=" + record.valueType()))
                                        .reduce(record, store, batch);
                                return null;
                            });

                    long entityKey = extractEntityKey(record);
                    if (entityKey > 0L) {
                        store.putProjectionPending(
                                new ProjectionPendingEntry(record.walSequence(), record.valueType(), entityKey),
                                batch);
                    }
                    if ("PROCESS_INSTANCE".equalsIgnoreCase(record.valueType())) {
                        JsonNode value = record.value();
                        if (value != null && !value.isMissingNode()) {
                            String bpmnElementType = value.path("bpmnElementType").asText("");
                            if (!bpmnElementType.isEmpty()
                                    && !"PROCESS".equals(bpmnElementType)
                                    && !"SEQUENCE_FLOW".equals(bpmnElementType)) {
                                Long elementKey = record.key();
                                if (elementKey == null || elementKey <= 0L) {
                                    long fallback = value.path("elementInstanceKey").asLong();
                                    elementKey = fallback > 0L ? fallback : null;
                                }
                                if (elementKey != null) {
                                    store.putProjectionPending(
                                            new ProjectionPendingEntry(
                                                    record.walSequence(), "ELEMENT_INSTANCE", elementKey),
                                            batch);
                                }
                            }
                        }
                    }

                    // Timeline pending — lookup environmentId từ ProcessInstanceState (cache-aside)
                    if (timelineOutboxBuilder != null) {
                        Long piKey = record.processInstanceKey();
                        if (piKey != null && piKey > 0L) {
                            ProcessInstanceState pi = store
                                    .get(KeySpace.PROCESS_INSTANCE, piKey, ProcessInstanceState.class)
                                    .orElse(null);
                            UUID envId = pi != null ? pi.environmentId() : null;

                            String timelinePayload = timelineOutboxBuilder.buildFromRecord(record, envId);
                            if (timelinePayload != null) {
                                store.putTimelinePending(
                                        record.walSequence(), Math.abs(piKey), timelinePayload, batch);
                            }
                        }
                    }

                    succeeded.add(record);
                    checkpointableSeqs.add(record.walSequence());

                    if (LOG.isTraceEnabled()) {
                        LOG.trace(
                                "batch_reduce pShard={} seq={} valueType={} intent={} entityKey={} status=ok",
                                physicalShardId,
                                record.walSequence(),
                                record.valueType(),
                                record.intent(),
                                entityKey);
                    }
                } catch (RuntimeException e) {
                    LOG.error(
                            "record_reduce_failed pShard={} seq={} valueType={} intent={} error={}",
                            physicalShardId,
                            record.walSequence(),
                            record.valueType(),
                            record.intent(),
                            e.getMessage(),
                            e);

                    // Ghi dead-letter để admin replay thủ công (separate transaction)
                    try {
                        deadLetterPort.record(record, "reducer_failed:" + record.valueType(), e);
                    } catch (RuntimeException dlqEx) {
                        LOG.error(
                                "dead_letter_write_failed seq={} error={}",
                                record.walSequence(),
                                dlqEx.getMessage());
                    }

                    // FIX partial-write: reducer có thể đã ghi một phần state vào `batch` trước khi
                    // throw. Không thể rollback từng entry của WriteBatch → discard toàn bộ batch.
                    // try-with-resources sẽ close mà không write() → RocksDB không có partial state.
                    // Checkpoint không advance → record sẽ replay từ WAL khi restart.
                    throw new RuntimeException(
                            "Reducer failed seq="
                                    + record.walSequence()
                                    + " valueType="
                                    + record.valueType()
                                    + " — batch discarded to preserve consistency",
                            e);
                }
            }

            int reduceFailed = fresh.size() - succeeded.size();
            long reduceMs = (System.nanoTime() - reduceStartNanos) / 1_000_000L;
            if (reduceFailed > 0) {
                LOG.warn(
                        "batch_reduce_done pShard={} total={} fresh={} succeeded={} failed={} reduceMs={}",
                        physicalShardId,
                        records.size(),
                        fresh.size(),
                        succeeded.size(),
                        reduceFailed,
                        reduceMs);
            } else if (LOG.isDebugEnabled()) {
                LOG.debug(
                        "batch_reduce_done pShard={} total={} fresh={} succeeded={} failed=0 reduceMs={}",
                        physicalShardId,
                        records.size(),
                        fresh.size(),
                        succeeded.size(),
                        reduceMs);
            }

            // 4b. Advance checkpoint CONTIGUOUS per-vShard
            metrics.timeCheckpoint(
                    () -> {
                        advanceCheckpointContiguous(batch, store, checkpointableSeqs, sequenceToVShard);
                        return null;
                    });

            // 4c. Commit WriteBatch
            if (batch.count() > 0) {
                long commitStart = System.nanoTime();
                // Metric name giữ nguyên ("wal_append") để tương thích dashboard cũ,
                // nhưng thực tế track RocksDB durable write.
                metrics.timeWalAppend(
                        () -> {
                            store.write(batch);
                            return null;
                        });
                long commitMs = (System.nanoTime() - commitStart) / 1_000_000L;
                long totalMs = (System.nanoTime() - startNanos) / 1_000_000L;

                if (LOG.isDebugEnabled()) {
                    LOG.debug(
                            "batch_committed pShard={} records={} fresh={} succeeded={} commitMs={} totalMs={}",
                            physicalShardId,
                            records.size(),
                            fresh.size(),
                            succeeded.size(),
                            commitMs,
                            totalMs);
                }
                if (commitMs > SLOW_COMMIT_MS) {
                    LOG.warn(
                            "batch_commit_slow pShard={} records={} commitMs={}",
                            physicalShardId,
                            records.size(),
                            commitMs);
                }
            }

        } catch (RuntimeException commitFailure) {
            // Nhánh này bắt CẢ:
            // (a) reducer fail → rethrow từ vòng reduce (batch bị discard)
            // (b) commit RocksDB fail (disk full, corruption...)
            LOG.error(
                    "batch_commit_failed pShard={} recordCount={} freshCount={} — invalidating state cache",
                    physicalShardId,
                    records.size(),
                    fresh.size(),
                    commitFailure);
            try {
                store.invalidateCache();
            } catch (RuntimeException cacheErr) {
                LOG.error(
                        "cache_invalidation_failed pShard={} error={}",
                        physicalShardId,
                        cacheErr.getMessage(),
                        cacheErr);
            }

            metrics.recordBatchFailed(records.size());
            throw commitFailure;
        }

        // ---- 5. Mark dedup SAU commit thành công ----
        if (!succeeded.isEmpty()) {
            try {
                dedupPort.markProcessedBatch(succeeded);
            } catch (RuntimeException e) {
                LOG.warn("dedup_mark_failed error={}", e.getMessage());
            }
        }

        // ---- 6. Metrics + log ----
        long elapsedNanos = System.nanoTime() - startNanos;
        metrics.recordBatchCompleted(records.size(), succeeded.size(), elapsedNanos);

        int failedCount = fresh.size() - succeeded.size();
        if (failedCount > 0) {
            LOG.warn(
                    "batch_processed_with_failures pShard={} total={} fresh={} succeeded={} failed={}"
                            + " latencyMs={}",
                    physicalShardId,
                    records.size(),
                    fresh.size(),
                    succeeded.size(),
                    failedCount,
                    elapsedNanos / 1_000_000L);
        } else {
            LOG.debug(
                    "batch_processed pShard={} total={} fresh={} skipped={} latencyMs={}",
                    physicalShardId,
                    records.size(),
                    fresh.size(),
                    records.size() - fresh.size(),
                    elapsedNanos / 1_000_000L);
        }
    }

    /**
     * Priority thấp = reduce trước.
     *
     * <ul>
     *   <li>0: PROCESS_INSTANCE với {@code bpmnElementType=PROCESS} — tạo ProcessInstanceState
     *   <li>1: PROCESS_INSTANCE khác — element instance, cần pi đã có
     *   <li>2: VARIABLE / JOB / INCIDENT / USER_TASK — cần pi hoặc element đã có
     * </ul>
     */
    private static int reducerPriority(ZeebeExportedRecord r) {
        String vt = r.valueType() == null ? "" : r.valueType().trim().toUpperCase();
        if ("PROCESS_INSTANCE".equals(vt)) {
            String bpmnElementType = r.value() == null ? "" : r.value().path("bpmnElementType").asText("");
            return "PROCESS".equals(bpmnElementType) ? 0 : 1;
        }
        return 2;
    }

    /**
     * Advance checkpoint CONTIGUOUS per-vShard trong RocksDB.
     *
     * <p>Mỗi vShard có checkpoint riêng, key = vShardId. Chỉ advance qua những sequence liên tiếp —
     * dừng ngay khi có hole (record fail). Checkpoint được ghi vào CÙNG WriteBatch với state → atomic.
     */
    private void advanceCheckpointContiguous(
            WriteBatch batch,
            PShardStateStore store,
            Set<Long> checkpointableSeqs,
            Map<Long, Integer> sequenceToVShard) {

        if (checkpointableSeqs.isEmpty())
            return;

        // Group sequence theo vShard
        Map<Integer, List<Long>> seqsByVShard = new HashMap<>();
        for (Long seq : checkpointableSeqs) {
            Integer vShardId = sequenceToVShard.get(seq);
            if (vShardId == null) {
                LOG.warn("checkpoint_vshard_missing seq={} — bỏ qua checkpoint cho record này", seq);
                continue;
            }
            seqsByVShard.computeIfAbsent(vShardId, k -> new ArrayList<>()).add(seq);
        }

        for (Map.Entry<Integer, List<Long>> entry : seqsByVShard.entrySet()) {
            int vShardId = entry.getKey();
            List<Long> seqs = entry.getValue();
            seqs.sort(Long::compareTo);

            long current = store.lastProcessedSequence(vShardId);
            long contiguous = current;

            for (long seq : seqs) {
                if (seq <= contiguous)
                    continue;
                if (seq == contiguous + 1)
                    contiguous = seq;
                else
                    break; // hole → dừng
            }

            if (contiguous > current) {
                try {
                    batch.put(store.cf(KeySpace.CHECKPOINT), intKey(vShardId), longValue(contiguous));
                    if (LOG.isDebugEnabled()) {
                        LOG.debug(
                                "batch_checkpoint pShard={} vShard={} from={} to={}",
                                store.pShardId(),
                                vShardId,
                                current,
                                contiguous);
                    }
                } catch (RocksDBException e) {
                    throw new IllegalStateException(
                            "Failed to write checkpoint vShard=" + vShardId + " seq=" + contiguous, e);
                }
            }
        }
    }

    /**
     * Trích entity key để ProjectionWorker đọc state từ RocksDB.
     *
     * <p>Mỗi valueType có key riêng: JOB → jobKey; PROCESS_INSTANCE → processInstanceKey; USER_TASK
     * → userTaskKey; INCIDENT → incidentKey; VARIABLE → processInstanceKey (composite — đọc theo
     * pi).
     */
    private long extractEntityKey(ZeebeExportedRecord r) {
        String valueType = r.valueType();
        if (valueType == null || valueType.isBlank()) {
            return r.key() != null ? r.key() : 0L;
        }
        return switch (valueType.trim().toUpperCase()) {
            case "JOB" -> r.jobKey() != null ? r.jobKey() : 0L;
            case "PROCESS_INSTANCE" -> r.processInstanceKey() != null ? r.processInstanceKey() : 0L;
            case "USER_TASK" -> r.value() == null ? 0L : r.value().path("userTaskKey").asLong();
            case "INCIDENT" -> r.key() != null ? r.key() : 0L;
            case "VARIABLE" -> r.processInstanceKey() != null ? r.processInstanceKey() : 0L;
            default -> r.key() != null ? r.key() : 0L;
        };
    }

    private static byte[] intKey(int v) {
        return ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(v).array();
    }

    private static byte[] longValue(long v) {
        return ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(v).array();
    }
}