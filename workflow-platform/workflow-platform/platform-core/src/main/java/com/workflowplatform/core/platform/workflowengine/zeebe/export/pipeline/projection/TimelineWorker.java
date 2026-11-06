package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TimelineWorker {

    private static final Logger LOG = LoggerFactory.getLogger(TimelineWorker.class);
    private static final int MAX_PER_SHARD = 1000;
    private static final int MAX_SKIP_ATTEMPTS = 5;
    private static final int SKIP_COUNTS_SIZE_LIMIT = 10_000;
    private final PShardStateStoreRegistry stateStores;
    private final PartitionConfig partitionConfig;
    private final TimelineBatchWriter writer;

    /** (pShardId:sequence) → số cycle liên tiếp bị skip. */
    private final ConcurrentMap<String, Integer> skipCounts = new ConcurrentHashMap<>();

    @Scheduled(fixedDelayString = "${platform.zeebe-export.timeline.poll-interval-ms:200}")
    public void drainAndWrite() {
        int pCount = partitionConfig.physicalShardCount();
        long totalDrained = 0L;
        long totalWritten = 0L;
        long totalFailed = 0L;
        long totalSkipped = 0L;
        long totalDeadLettered = 0L;

        for (int p = 0; p < pCount; p++) {
            final int pShardId = p;
            PShardStateStore store = stateStores.get(pShardId);
            List<TimelinePendingEntry> entries = store.scanTimelinePending(MAX_PER_SHARD);
            if (entries.isEmpty())
                continue;
            totalDrained += entries.size();

            try {
                TimelineBatchWriter.WriteResult result = writer.writeBatch(entries);

                if (!result.written().isEmpty()) {
                    store.deleteTimelinePending(result.written());
                    totalWritten += result.written().size();
                    result.written().forEach(e -> skipCounts.remove(skipKey(pShardId, e.sequence())));
                }

                if (!result.skipped().isEmpty()) {
                    totalSkipped += result.skipped().size();

                    List<TimelinePendingEntry> giveUp = new ArrayList<>();
                    for (TimelinePendingEntry e : result.skipped()) {
                        String key = skipKey(pShardId, e.sequence());
                        int n = skipCounts.merge(key, 1, Integer::sum);
                        if (n >= MAX_SKIP_ATTEMPTS) {
                            giveUp.add(e);
                        }
                    }

                    if (!giveUp.isEmpty()) {
                        store.deleteTimelinePending(giveUp);
                        giveUp.forEach(e -> skipCounts.remove(skipKey(pShardId, e.sequence())));
                        totalDeadLettered += giveUp.size();
                        LOG.error(
                                "timeline_dead_letter pShard={} count={} afterAttempts={} sampleSeq={}"
                                        + " — payload thiếu environmentId, không thể recover",
                                pShardId,
                                giveUp.size(),
                                MAX_SKIP_ATTEMPTS,
                                giveUp.get(0).sequence());
                    } else {
                        TimelinePendingEntry sample = result.skipped().get(0);
                        int attempt = skipCounts.getOrDefault(skipKey(pShardId, sample.sequence()), 0);
                        LOG.warn(
                                "timeline_skipped pShard={} count={} sampleSeq={} attempt={}/{}"
                                        + " reason=missing_or_invalid_env",
                                pShardId,
                                result.skipped().size(),
                                sample.sequence(),
                                attempt,
                                MAX_SKIP_ATTEMPTS);
                    }
                }
            } catch (RuntimeException e) {
                totalFailed += entries.size();
                LOG.error(
                        "timeline_batch_failed pShard={} count={} error={}",
                        pShardId,
                        entries.size(),
                        e.getMessage());
            }
        }

        if (totalFailed > 0 || totalSkipped > 0 || totalDeadLettered > 0) {
            LOG.warn(
                    "timeline_cycle_completed drained={} written={} failed={} skipped={} deadLettered={}",
                    totalDrained,
                    totalWritten,
                    totalFailed,
                    totalSkipped,
                    totalDeadLettered);
        } else if (totalDrained > 0 && LOG.isDebugEnabled()) {
            LOG.debug("timeline_cycle_completed drained={} written={}", totalDrained, totalWritten);
        }

        if (skipCounts.size() > SKIP_COUNTS_SIZE_LIMIT) {
            LOG.warn(
                    "timeline_skip_counts_clear size={} — defensive reset (không có entry bị xoá bởi path khác)",
                    skipCounts.size());
            skipCounts.clear();
        }
    }

    private static String skipKey(int pShardId, long sequence) {
        return pShardId + ":" + sequence;
    }

    public long totalPending() {
        int pCount = partitionConfig.physicalShardCount();
        long total = 0L;
        for (int p = 0; p < pCount; p++) {
            total += stateStores.get(p).timelinePendingCount();
        }
        return total;
    }
}