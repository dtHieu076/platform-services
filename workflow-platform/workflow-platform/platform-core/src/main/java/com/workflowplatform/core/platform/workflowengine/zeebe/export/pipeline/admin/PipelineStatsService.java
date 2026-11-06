package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionOutboxRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelineWorker;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportDeadLetterRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Service build pipeline stats — dùng chung cho REST controller và realtime publisher.
 *
 * <p><b>Cache:</b> {@code unresolvedDeadLetters} là 1 COUNT query DB. Với scheduler chạy mỗi 2s, ta
 * cache giá trị này trong {@code DEAD_LETTER_CACHE_TTL_MS} để tránh bão query.
 */
@Service
@RequiredArgsConstructor
public class PipelineStatsService {

    private static final long DEAD_LETTER_CACHE_TTL_MS = 10_000L;

    private final ShardedWriteAheadLog wal;
    private final PShardStateStoreRegistry stateStores;
    private final PartitionConfig partitionConfig;
    private final BatchConfig batchConfig;
    private final BackpressureGate backpressureGate;
    private final ResizeCoordinator resizeCoordinator;
    private final ZeebeExportDeadLetterRepository deadLetterRepository;
    private final ProjectionOutboxRegistry projectionOutbox;
    private final TimelineWorker timelineWorker;

    private final AtomicReference<DeadLetterCache> deadLetterCache = new AtomicReference<>();

    // ============================================================
    // PUBLIC
    // ============================================================

    /** Trả về DTO stats (dùng cho REST endpoint). */
    public PipelineStats snapshot() {
        return new PipelineStats(
                wal.maxLastAppendedSequence(),
                wal.maxLastDurableSequence(),
                wal.maxLastAppendedSequence() - wal.maxLastDurableSequence(),
                backpressureGate.currentInflight(),
                backpressureGate.maxInflight(),
                partitionConfig.virtualShardCount(),
                resizeCoordinator.currentAssignment().physicalShardCount(),
                batchConfig.size(),
                batchConfig.lingerMs(),
                checkpointCount(),
                unresolvedDeadLetters(),
                projectionOutbox.totalPendingAcrossShards(),
                projectionOutbox.totalProjected(),
                projectionOutbox.totalFailed(),
                timelineWorker.totalPending(),
                Instant.now());
    }

    /** Trả về Map phẳng (dùng cho WS payload — FE deserialize trực tiếp). */
    public Map<String, Object> snapshotAsMap() {
        PipelineStats s = snapshot();
        Map<String, Object> m = new HashMap<>();
        m.put("walLastAppendedSequence", s.walLastAppendedSequence());
        m.put("walLastDurableSequence", s.walLastDurableSequence());
        m.put("walDurableLag", s.walDurableLag());
        m.put("inflightRecords", s.inflightRecords());
        m.put("maxInflightRecords", s.maxInflightRecords());
        m.put("virtualShardCount", s.virtualShardCount());
        m.put("physicalShardCount", s.physicalShardCount());
        m.put("batchSize", s.batchSize());
        m.put("batchLingerMs", s.batchLingerMs());
        m.put("checkpointCount", s.checkpointCount());
        m.put("unresolvedDeadLetters", s.unresolvedDeadLetters());
        m.put("sampledAt", s.sampledAt().toString());
        m.put("timelinePendingCount", s.timelinePendingCount());
        return m;
    }

    // ============================================================
    // PRIVATE
    // ============================================================
    private int checkpointCount() {
        int total = 0;
        int pCount = partitionConfig.physicalShardCount();
        for (int p = 0; p < pCount; p++) {
            total += stateStores.get(p).allCheckpoints().size();
        }
        return total;
    }

    private long unresolvedDeadLetters() {
        long now = System.currentTimeMillis();
        DeadLetterCache cached = deadLetterCache.get();
        if (cached != null && (now - cached.sampledAtMs()) < DEAD_LETTER_CACHE_TTL_MS) {
            return cached.count();
        }
        long count = deadLetterRepository.countByResolvedAtIsNull();
        deadLetterCache.set(new DeadLetterCache(count, now));
        return count;
    }

    private record DeadLetterCache(long count, long sampledAtMs) {
    }

    // ============================================================
    // DTO (giữ tương thích với PipelineAdminController.PipelineStats)
    // ============================================================

    public record PipelineStats(
            long walLastAppendedSequence,
            long walLastDurableSequence,
            long walDurableLag,
            long inflightRecords,
            long maxInflightRecords,
            int virtualShardCount,
            int physicalShardCount,
            int batchSize,
            long batchLingerMs,
            int checkpointCount,
            long unresolvedDeadLetters,
            long projectionPendingCount,
            long projectionTotalProjected,
            long projectionTotalFailed,
            long timelinePendingCount,
            Instant sampledAt) {
    }
}
