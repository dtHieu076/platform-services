package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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
            long pending = outbox.totalPendingAcrossShards();
            if (pending > 0) {
                LOG.info("projection_lag pendingAcrossShards={}", pending);
            }
            return;
        }

        int totalEntries = shards.stream().mapToInt(s -> s.entries().size()).sum();
        if (LOG.isDebugEnabled()) {
            Map<Integer, Integer> perShard = new HashMap<>();
            for (var s : shards)
                perShard.put(s.pShardId(), s.entries().size());
            LOG.debug("projection_drained totalPending={} perShard={}", totalEntries, perShard);
        }

        long cycleStart = System.nanoTime();
        AtomicInteger totalSuccess = new AtomicInteger();
        AtomicInteger totalFailed = new AtomicInteger();

        shards.parallelStream()
                .forEach(
                        shard -> {
                            int pShardId = shard.pShardId();
                            var entries = shard.entries();
                            long batchStart = System.nanoTime();

                            try {
                                writer.writeBatch(pShardId, entries);
                                outbox.markProjected(pShardId, entries);
                                totalSuccess.addAndGet(entries.size());
                                long batchMs = (System.nanoTime() - batchStart) / 1_000_000L;

                                if (LOG.isDebugEnabled()) {
                                    LOG.debug(
                                            "projection_batch pShard={} count={} durationMs={}",
                                            pShardId,
                                            entries.size(),
                                            batchMs);
                                }
                            } catch (RuntimeException ex) {
                                totalFailed.addAndGet(entries.size());
                                outbox.markFailed(entries.size());
                                LOG.error(
                                        "projection_batch_failed pShard={} count={} error={}",
                                        pShardId,
                                        entries.size(),
                                        ex.getMessage(),
                                        ex);
                            }
                        });

        long pending = outbox.totalPendingAcrossShards();
        long cycleMs = (System.nanoTime() - cycleStart) / 1_000_000L;
        int success = totalSuccess.get();
        int failed = totalFailed.get();
        if (pending > 0 || failed > 0) {
            LOG.info(
                    "projection_lag pendingAcrossShards={} cycleSuccess={} cycleFailed={} cycleMs={}",
                    pending,
                    success,
                    failed,
                    cycleMs);
        }
    }
}