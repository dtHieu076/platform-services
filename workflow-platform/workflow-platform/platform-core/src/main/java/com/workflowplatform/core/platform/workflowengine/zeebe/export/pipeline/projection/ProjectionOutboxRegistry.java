package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Facade đọc/ghi projection-pending trên tất cả pShard.
 *
 * <p>Thay thế {@code ProjectionOutbox} in-memory cũ. Dữ liệu nằm trong CF PROJECTION_PENDING của
 * RocksDB nên durable và tự recovery.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectionOutboxRegistry {

  private final PShardStateStoreRegistry stateStores;
  private final PartitionConfig partitionConfig;

  private final AtomicLong totalDrained = new AtomicLong();
  private final AtomicLong totalProjected = new AtomicLong();
  private final AtomicLong totalFailed = new AtomicLong();

  /**
   * Drain tối đa {@code perShardLimit} entry từ mỗi pShard.
   *
   * @return danh sách (pShardId, entry)
   */
  public List<ShardEntries> drainAll(int perShardLimit) {
    List<ShardEntries> out = new ArrayList<>();
    int pCount = partitionConfig.physicalShardCount();
    for (int p = 0; p < pCount; p++) {
      PShardStateStore store = stateStores.get(p);
      List<ProjectionPendingEntry> entries = store.scanProjectionPending(perShardLimit);
      if (!entries.isEmpty()) {
        out.add(new ShardEntries(p, entries));
        totalDrained.addAndGet(entries.size());
      }
    }
    return out;
  }

  public void markProjected(int pShardId, List<ProjectionPendingEntry> entries) {
    if (entries == null || entries.isEmpty()) return;
    stateStores.get(pShardId).deleteProjectionPending(entries);
    totalProjected.addAndGet(entries.size());
  }

  public void markFailed(int count) {
    totalFailed.addAndGet(count);
  }

  public long totalDrained() {
    return totalDrained.get();
  }

  public long totalProjected() {
    return totalProjected.get();
  }

  public long totalFailed() {
    return totalFailed.get();
  }

  /** Đếm chính xác số entry PROJECTION_PENDING của từng Physical Shard. */
  public List<ShardPendingCount> exactPendingCountsByShard() {
    int count = partitionConfig.physicalShardCount();

    List<ShardPendingCount> result = new ArrayList<>(count);

    for (int p = 0; p < count; p++) {
      long pendingCount = stateStores.get(p).exactProjectionPendingCount();

      result.add(new ShardPendingCount(p, pendingCount));
    }

    return List.copyOf(result);
  }

  public record ShardPendingCount(int physicalShardId, long pendingCount) {}

  public long totalPendingAcrossShards() {
    long total = 0L;
    for (int p = 0; p < partitionConfig.physicalShardCount(); p++) {
      total += stateStores.get(p).projectionPendingCount();
    }
    return total;
  }

  public record ShardEntries(int pShardId, List<ProjectionPendingEntry> entries) {}
}
