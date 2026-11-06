package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Giữ mapping {@code vShard → pShard} hiện tại và cung cấp thao tác swap mapping khi resize.
 */
@Component
public class ResizeCoordinator {

    private static final Logger LOG = LoggerFactory.getLogger(ResizeCoordinator.class);
    private static final long MIN_RESIZE_INTERVAL_MS = 2_000L;

    private final PartitionConfig config;
    private final AtomicReference<PartitionAssignment> currentAssignment;
    private final AtomicBoolean resizing = new AtomicBoolean(false);
    private final AtomicLong lastResizeAt = new AtomicLong(0L);

    public ResizeCoordinator(PartitionConfig config) {
        this.config = Objects.requireNonNull(config, "config");
        this.currentAssignment = new AtomicReference<>(
                PartitionAssignment.build(config.virtualShardCount(), config.physicalShardCount()));
        LOG.info(
                "resize_coordinator_initialized virtualShardCount={} physicalShardCount={}",
                config.virtualShardCount(),
                config.physicalShardCount());
    }

    public PartitionAssignment currentAssignment() {
        return currentAssignment.get();
    }

    public PartitionAssignment resize(int newPhysicalShardCount) {
        if (newPhysicalShardCount <= 0 || newPhysicalShardCount > config.virtualShardCount()) {
            throw new IllegalArgumentException(
                    "newPhysicalShardCount phải trong (0, "
                            + config.virtualShardCount()
                            + "], hiện tại: "
                            + newPhysicalShardCount);
        }

        long now = System.currentTimeMillis();
        long sinceLastResize = now - lastResizeAt.get();
        if (sinceLastResize < MIN_RESIZE_INTERVAL_MS) {
            throw new IllegalStateException(
                    "resize quá gần lần trước: "
                            + sinceLastResize
                            + "ms, tối thiểu "
                            + MIN_RESIZE_INTERVAL_MS
                            + "ms");
        }

        if (!resizing.compareAndSet(false, true)) {
            throw new IllegalStateException("đang có resize khác chạy");
        }

        try {
            PartitionAssignment old = currentAssignment.get();
            PartitionAssignment next = PartitionAssignment.build(config.virtualShardCount(), newPhysicalShardCount);

            Map<Integer, List<Integer>> movements = next.computeMovements(old);
            LOG.info(
                    "partition_resize_movements fromCount={} toCount={} affectedPShards={}",
                    old.physicalShardCount(),
                    newPhysicalShardCount,
                    movements.size());

            currentAssignment.set(next);
            lastResizeAt.set(System.currentTimeMillis());

            LOG.info("partition_resize_completed newCount={}", newPhysicalShardCount);
            return next;
        } finally {
            resizing.set(false);
        }
    }
}