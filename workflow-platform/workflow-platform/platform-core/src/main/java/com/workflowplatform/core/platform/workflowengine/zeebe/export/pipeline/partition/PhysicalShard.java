package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Physical shard — worker thật, chạy trên một virtual thread.
 *
 * <p>Mỗi physical shard consume một tập virtual shard. Tập này được xác định bởi {@link
 * PartitionAssignment}. Khi số physical shard thay đổi runtime, tập vShard của từng pShard được
 * recompute.
 *
 * <p><b>Threading model:</b> mỗi pShard có đúng một virtual thread. Virtual thread rẻ hơn OS thread
 * rất nhiều (chỉ vài KB thay vì vài MB), nên ta có thể có hàng trăm pShard mà không lo memory.
 */
public final class PhysicalShard {

  private final int shardId;
  private final CopyOnWriteArrayList<Integer> ownedVShardIds;
  private final AtomicInteger processedBatches = new AtomicInteger();
  private final AtomicInteger processedRecords = new AtomicInteger();

  private volatile Thread worker;

  public PhysicalShard(int shardId) {
    if (shardId < 0) {
      throw new IllegalArgumentException("shardId must be non-negative");
    }
    this.shardId = shardId;
    this.ownedVShardIds = new CopyOnWriteArrayList<>();
  }

  public int shardId() {
    return shardId;
  }

  public List<Integer> ownedVShardIds() {
    return List.copyOf(ownedVShardIds);
  }

  /**
   * Cập nhật tập vShard mà pShard này sở hữu. Được gọi bởi {@link ResizeCoordinator} khi cần
   * rebalance.
   */
  public void setOwnedVShards(List<Integer> vShardIds) {
    Objects.requireNonNull(vShardIds, "vShardIds");
    ownedVShardIds.clear();
    ownedVShardIds.addAll(vShardIds);
  }

  public void attachWorker(Thread worker) {
    this.worker = worker;
  }

  public Thread worker() {
    return worker;
  }

  public int processedBatches() {
    return processedBatches.get();
  }

  public int processedRecords() {
    return processedRecords.get();
  }

  public void recordBatchProcessed(int recordCount) {
    processedBatches.incrementAndGet();
    processedRecords.addAndGet(recordCount);
  }
}
