package com.workflowplatform.core.platform.workflowengine.zeebe.export.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeClusterIdentity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.mapper.ZeebeExportMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability.PipelineMetrics;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionRouter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalAppendResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.coalesce.CoalescerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.config.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Ingest pipeline: parse → route → WAL append → await durable → enqueue vShard.
 *
 * <p>Khác hoàn toàn với impl cũ: KHÔNG có in-memory queue đơn thuần; WAL là durability layer,
 * vShard là dispatch layer. ACK chỉ được trả sau khi entry đã fsync.
 */
@Service
@RequiredArgsConstructor
public class IngestZeebeRecordBatchServiceImpl implements IngestZeebeRecordBatchService {

    private static final Logger LOG = LoggerFactory.getLogger(IngestZeebeRecordBatchServiceImpl.class);

    private final ObjectMapper objectMapper;
    private final ShardedWriteAheadLog shardedWal;
    private final CoalescerRegistry coalescerRegistry;
    private final PartitionRouter router;
    private final ResizeCoordinator resizeCoordinator;
    private final Map<Integer, VirtualShard> virtualShards;
    private final BackpressureGate backpressureGate;
    private final PipelineMetrics metrics;
    private final WalConfig walConfig;
    private final ZeebeClusterIdentity clusterIdentity;

    private final Executor dispatchExecutor = Executors
            .newThreadPerTaskExecutor(Thread.ofVirtual().name("ingest-dispatch-", 0).factory());
    private final AtomicLong totalBatches = new AtomicLong();
    private final AtomicLong totalInputRecords = new AtomicLong();
    private final AtomicLong totalAcceptedRecords = new AtomicLong();

    @Value("${platform.zeebe.webhook-secret:}")
    private String signatureSecret;

    @Override
    public ZeebeIngestReceiptResponse ingest(IngestZeebeRecordBatchRequest request) {
        try {
            return ingestAsync(request).join();
        } catch (CompletionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re)
                throw re;
            throw e;
        }
    }

    @Override
    public CompletableFuture<ZeebeIngestReceiptResponse> ingestAsync(
            IngestZeebeRecordBatchRequest request) {

        Objects.requireNonNull(request, "request");
        long batchSeq = totalBatches.incrementAndGet();

        // ============================================================
        // NHÓM SYNC — chạy trên caller thread, fail-fast trước khi nhận trách nhiệm
        // ============================================================

        // ---- Bước 1: Verify HMAC signature ----
        boolean sigOk = verifySignature(request.payload(), request.signature());
        if (!sigOk) {
            LOG.warn("ingest_signature result=fail batchSeq={}", batchSeq);
            return CompletableFuture.failedFuture(
                    BusinessException.of(ErrorCode.VALIDATION_ERROR, "ZEEBE_EXPORT_SIGNATURE_INVALID"));
        }
        LOG.debug("ingest_signature result=pass batchSeq={}", batchSeq);

        // ---- Bước 2: Parse payload JSON → List<ZeebeExportedRecord> ----
        final List<ZeebeExportedRecord> records;
        try {
            records = parseRecords(request.payload());
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
        LOG.debug(
                "ingest_parsed batchSeq={} inputCount={}", batchSeq, records.size());

        final int inputSize = records.size();
        if (inputSize == 0) {
            return CompletableFuture.completedFuture(new ZeebeIngestReceiptResponse(0, 0));
        }

        // ---- Bước 3: Filter theo record.handled() ----
        // Chỉ giữ 5 valueType: PROCESS_INSTANCE, VARIABLE, JOB, INCIDENT, USER_TASK.
        List<ZeebeExportedRecord> acceptedTmp = new ArrayList<>(inputSize);
        Map<String, Integer> skippedByType = new HashMap<>();
        for (ZeebeExportedRecord r : records) {
            if (r.handled()) {
                acceptedTmp.add(r);
            } else {
                skippedByType.merge(r.valueType() == null ? "null" : r.valueType(), 1, Integer::sum);
            }
        }
        final int acceptedCount = acceptedTmp.size();
        LOG.info(
                "ingest_filtered batchSeq={} input={} accepted={} skippedByType={}",
                batchSeq,
                inputSize,
                acceptedCount,
                skippedByType);
        if (acceptedCount == 0) {
            // Không có record nào Core quan tâm → trả receipt ngay, không acquire backpressure.
            return CompletableFuture.completedFuture(new ZeebeIngestReceiptResponse(inputSize, 0));
        }
        final List<ZeebeExportedRecord> accepted = acceptedTmp;

        // ---- Bước 4: Validate routing key ----
        // Mỗi record phải có piKey > 0 HOẶC key > 0 để router tính được vShard.
        // Thiếu cả hai = lỗi producer, fail sớm — không để record "mồ côi" vào pipeline.
        for (ZeebeExportedRecord r : accepted) {
            boolean hasPik = r.processInstanceKey() != null && r.processInstanceKey() > 0L;
            boolean hasKey = r.key() != null && r.key() > 0L;
            if (!hasPik && !hasKey) {
                return CompletableFuture.failedFuture(
                        new IllegalStateException(
                                "ZEEBE_INGEST_RECORD_MISSING_ROUTING_KEY valueType=" + r.valueType()));
            }
        }

        // ---- Bước 5: Acquire backpressure ----
        // RANH GIỚI TRÁCH NHIỆM: từ đây hệ thống "sở hữu" acceptedCount record.
        // Mọi nhánh fail từ đây phải release(acceptedCount) hoặc release(dropped)
        // — hoặc để BatchPipeline release sau khi consume xong.
        try {
            backpressureGate.acquire(acceptedCount);
            LOG.debug(
                    "backpressure action=granted batchSeq={} requesting={} inflight={}",
                    batchSeq,
                    acceptedCount,
                    backpressureGate.currentInflight());
        } catch (RuntimeException e) {
            LOG.warn(
                    "backpressure action=rejected batchSeq={} requesting={} inflight={} max={}",
                    batchSeq,
                    acceptedCount,
                    backpressureGate.currentInflight(),
                    backpressureGate.maxInflight());
            return CompletableFuture.failedFuture(e);
        }

        // ---- Bước 6: Build WalEntry ----
        // sequence = 0L là placeholder — sequence thật do WAL cấp khi coalescer append.
        List<WalEntry> walEntries = new ArrayList<>(acceptedCount);
        for (ZeebeExportedRecord r : accepted) {
            walEntries.add(
                    new WalEntry(
                            0L,
                            r.timestamp() == null ? Instant.now() : r.timestamp(),
                            r.valueType(),
                            r.intent(),
                            r.processInstanceKey(),
                            r.key(),
                            serializePayload(r)));
        }

        // ---- Bước 7: Route + group theo pShard ----
        // Snapshot assignment 1 lần (không re-read trong loop) để tránh resize
        // giữa chừng làm record rơi vào 2 assignment khác nhau trong cùng batch.
        PartitionAssignment assignment = resizeCoordinator.currentAssignment();

        Map<Integer, List<WalEntry>> entriesByPShard = new HashMap<>();
        Map<Integer, List<ZeebeExportedRecord>> recordsByPShard = new HashMap<>();

        for (int i = 0; i < accepted.size(); i++) {
            ZeebeExportedRecord r = accepted.get(i);
            int vShardId = router.routeToVirtualShard(r);
            int pShardId = assignment.physicalShardFor(vShardId);

            if (LOG.isTraceEnabled()) {
                LOG.trace(
                        "ingest_routed batchSeq={} valueType={} intent={} piKey={} recordKey={} → vShard={}"
                                + " pShard={}",
                        batchSeq,
                        r.valueType(),
                        r.intent(),
                        r.processInstanceKey(),
                        r.key(),
                        vShardId,
                        pShardId);
            }

            // entriesByPShard và recordsByPShard cùng index, cùng thứ tự —
            // cần thiết vì ở bước 11 phải map sequence (từ WAL) ↔ record theo đúng vị trí.
            entriesByPShard.computeIfAbsent(pShardId, k -> new ArrayList<>()).add(walEntries.get(i));
            recordsByPShard.computeIfAbsent(pShardId, k -> new ArrayList<>()).add(r);
        }

        if (LOG.isDebugEnabled()) {
            Map<Integer, Integer> dist = new HashMap<>();
            for (var e : recordsByPShard.entrySet())
                dist.put(e.getKey(), e.getValue().size());
            LOG.debug("ingest_route_summary batchSeq={} pShardDistribution={}", batchSeq, dist);
        }

        // ---- Bước 8: Submit per-pShard vào coalescer ----
        // RANH GIỚI SYNC/ASYNC: từ đây trả về future chain.
        // Coalescer là async — HTTP thread không chờ WAL append nữa.
        Map<Integer, CompletableFuture<WalAppendResult>> futures = new HashMap<>();
        long submitStartNanos = System.nanoTime();
        try {
            for (Map.Entry<Integer, List<WalEntry>> e : entriesByPShard.entrySet()) {
                int pShardId = e.getKey();
                futures.put(pShardId, coalescerRegistry.get(pShardId).submit(e.getValue()));
            }
        } catch (RuntimeException e) {
            // Coalescer queue full → release toàn bộ vì chưa có record nào vào WAL.
            metrics.recordCoalescerSubmit(System.nanoTime() - submitStartNanos);
            backpressureGate.release(acceptedCount);
            LOG.warn(
                    "ingest_coalescer_submitted batchSeq={} status=fail error={}", batchSeq, e.getMessage());
            return CompletableFuture.failedFuture(e);
        }
        long submitMs = (System.nanoTime() - submitStartNanos) / 1_000_000L;
        metrics.recordCoalescerSubmit(System.nanoTime() - submitStartNanos);
        LOG.debug(
                "ingest_coalescer_submitted batchSeq={} status=ok pShardCount={} submitMs={}",
                batchSeq,
                entriesByPShard.size(),
                submitMs);

        // ============================================================
        // NHÓM ASYNC — future chain
        // ============================================================

        // ---- Bước 9: Await all coalescer futures ----
        // Sau bước này: mỗi WalEntry đã có sequence thật từ WAL
        // (WalAppendResult.firstSequence + index trong list).
        CompletableFuture<Void> allDone = CompletableFuture.allOf(futures.values().toArray(new CompletableFuture[0]));

        CompletableFuture<Map<Integer, WalAppendResult>> shardedWalFuture = allDone.thenApply(v -> {
            Map<Integer, WalAppendResult> out = new HashMap<>();
            futures.forEach((pShardId, f) -> out.put(pShardId, f.join()));
            return out;
        });

        // Nếu bất kỳ shard nào append fail → release toàn bộ (chưa enqueue gì).
        shardedWalFuture.whenComplete((res, err) -> {
            if (err != null)
                backpressureGate.release(acceptedCount);
        });

        // ---- Bước 10: [ĐIỀU KIỆN] Await durable ----
        // CHỈ chạy khi policy = ALWAYS. Policy BATCH/NEVER → skip, ACK trước fsync
        // (chấp nhận mất tối đa fsyncIntervalMs record khi crash đột ngột).
        CompletableFuture<Map<Integer, WalAppendResult>> durableFuture = shardedWalFuture;
        if (walConfig.resolveFsyncPolicy() == WalConfig.FsyncPolicy.ALWAYS) {
            durableFuture = shardedWalFuture.thenApplyAsync(
                    results -> {
                        long fsyncStart = System.nanoTime();
                        try {
                            for (Map.Entry<Integer, WalAppendResult> e : results.entrySet()) {
                                shardedWal.shardFor(e.getKey()).awaitDurable(e.getValue().lastSequence());
                            }
                            return results;
                        } finally {
                            long waitMs = (System.nanoTime() - fsyncStart) / 1_000_000L;
                            metrics.recordWalFsync(System.nanoTime() - fsyncStart);
                            LOG.debug(
                                    "ingest_durable_wait batchSeq={} shardCount={} waitMs={}",
                                    batchSeq,
                                    results.size(),
                                    waitMs);
                        }
                    },
                    dispatchExecutor);
        }

        // ---- Bước 11: Enqueue records vào VirtualShard queues ----
        // Gán sequence thật từ WAL cho từng record (theo đúng index trong list),
        // route lại vShardId (tất định — phải ra cùng vShard như bước 7),
        // rồi offer vào queue. Từ đây record do BatchPipeline sở hữu.
        return durableFuture
                .thenApplyAsync(
                        results -> {
                            long enqueueStart = System.nanoTime();
                            int queued;
                            try {
                                queued = enqueueSharded(recordsByPShard, results);
                            } finally {
                                metrics.recordVShardEnqueue(System.nanoTime() - enqueueStart);
                            }
                            long enqueueMs = (System.nanoTime() - enqueueStart) / 1_000_000L;

                            // Reconcile: dropped = record không vào được queue (queue full).
                            // Chỉ release phần dropped — phần queued giữ backpressure
                            // cho tới khi BatchPipeline consume xong.
                            int dropped = acceptedCount - queued;
                            if (dropped > 0) {
                                LOG.warn(
                                        "ingest_enqueued batchSeq={} input={} accepted={} queued={} dropped={}"
                                                + " enqueueMs={}",
                                        batchSeq,
                                        inputSize,
                                        acceptedCount,
                                        queued,
                                        dropped,
                                        enqueueMs);
                            } else {
                                LOG.info(
                                        "ingest_enqueued batchSeq={} input={} accepted={} queued={} dropped=0"
                                                + " enqueueMs={}",
                                        batchSeq,
                                        inputSize,
                                        acceptedCount,
                                        queued,
                                        enqueueMs);
                            }

                            totalInputRecords.addAndGet(inputSize);
                            totalAcceptedRecords.addAndGet(queued);
                            metrics.recordReceived(queued);

                            // ---- Bước 12: Return receipt ----
                            // inputSize = tổng nhận từ exporter, queued = thực sự vào pipeline.
                            return new ZeebeIngestReceiptResponse(inputSize, queued);
                        },
                        dispatchExecutor)
                .whenComplete((receipt, error) -> {
                    if (error != null) {
                        LOG.error(
                                "ingest_async_failed batchSeq={} input={} error={}",
                                batchSeq,
                                inputSize,
                                error.getMessage(),
                                error);
                    }
                });
    }

    @Override
    public void replayInternal(long originalWalSequence, IngestZeebeRecordBatchRequest request) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(request.payload(), "payload");

        List<ZeebeExportedRecord> records;
        try {
            records = parseRecords(request.payload());
        } catch (RuntimeException e) {
            throw new IllegalStateException("DEAD_LETTER_REPLAY_PARSE_FAILED", e);
        }
        if (records.isEmpty())
            return;

        List<ZeebeExportedRecord> accepted = new ArrayList<>();
        for (ZeebeExportedRecord r : records) {
            if (r.handled())
                accepted.add(r);
        }
        if (accepted.isEmpty())
            return;

        // Replay bỏ qua backpressure — admin chủ động.
        PartitionAssignment assignment = resizeCoordinator.currentAssignment();

        Map<Integer, List<WalEntry>> entriesByPShard = new HashMap<>();
        Map<Integer, List<ZeebeExportedRecord>> recordsByPShard = new HashMap<>();

        for (ZeebeExportedRecord r : accepted) {
            int vShardId = router.routeToVirtualShard(r);
            int pShardId = assignment.physicalShardFor(vShardId);

            WalEntry walEntry = new WalEntry(
                    0L,
                    r.timestamp() == null ? Instant.now() : r.timestamp(),
                    r.valueType(),
                    r.intent(),
                    r.processInstanceKey(),
                    r.key(),
                    serializePayload(r));

            entriesByPShard.computeIfAbsent(pShardId, k -> new ArrayList<>()).add(walEntry);
            recordsByPShard.computeIfAbsent(pShardId, k -> new ArrayList<>()).add(r);
        }

        // Append WAL cho từng pShard — không chờ durable (policy batch).
        Map<Integer, WalAppendResult> results = new HashMap<>();
        for (var e : entriesByPShard.entrySet()) {
            results.put(e.getKey(), coalescerRegistry.get(e.getKey()).submit(e.getValue()).join());
        }

        enqueueSharded(recordsByPShard, results);
        LOG.info(
                "dead_letter_replay_injected originalSeq={} accepted={}",
                originalWalSequence,
                accepted.size());
    }

    private int enqueueSharded(
            Map<Integer, List<ZeebeExportedRecord>> recordsByPShard,
            Map<Integer, WalAppendResult> walResults) {

        int queued = 0;
        int dropped = 0;

        for (Map.Entry<Integer, List<ZeebeExportedRecord>> e : recordsByPShard.entrySet()) {
            int pShardId = e.getKey();
            WalAppendResult result = walResults.get(pShardId);
            long seq = result.firstSequence();

            for (int i = 0; i < e.getValue().size(); i++) {
                ZeebeExportedRecord withSeq = e.getValue().get(i).withWalSequence(seq + i);
                int vShardId = router.routeToVirtualShard(withSeq);
                VirtualShard vs = virtualShards.get(vShardId);
                if (vs == null || !vs.offer(withSeq)) {
                    dropped++;
                    continue;
                }
                queued++;
            }
        }

        if (dropped > 0)
            backpressureGate.release(dropped);
        return queued;
    }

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
        String clusterId = clusterIdentity.clusterId();
        List<ZeebeExportedRecord> records = new ArrayList<>(root.size());
        for (JsonNode node : root) {
            records.add(ZeebeExportMapper.toDomain(node, 0L, clusterId));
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

    /** Xác thực chữ ký HMAC-SHA256 của request từ Zeebe Exporter. */
    private boolean verifySignature(String payload, String signature) {
        // Dev mode: chưa cấu hình secret → bỏ qua verify.
        if (signatureSecret == null || signatureSecret.isBlank()) {
            return true;
        }
        // Request không ký → không thể xác thực.
        if (signature == null || signature.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signatureSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            // Constant-time compare — KHÔNG dùng String.equals().
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            // NoSuchAlgorithmException / InvalidKeyException — không xảy ra trên JVM chuẩn,
            // nhưng fail-safe: deny và log để phát hiện sự cố môi trường (vd FIPS mode).
            LOG.warn("signature_verify_error error={}", ex.getMessage());
            return false;
        }
    }
}
