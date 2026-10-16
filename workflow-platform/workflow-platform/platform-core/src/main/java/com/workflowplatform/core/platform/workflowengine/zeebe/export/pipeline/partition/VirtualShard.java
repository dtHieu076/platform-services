package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Virtual shard — khe cắm logic cố định, không đổi runtime.
 *
 * <p>Số lượng vShard cố định (1024) vì đó là cơ sở cho hash routing: một {@code processInstanceKey}
 * luôn map vào cùng một vShard. Thay đổi vShard count sẽ rehash toàn bộ key → vi phạm ordering
 * per-instance.
 *
 * <p>Mỗi vShard có queue riêng để tách biệt backpressure giữa các instance. Record chờ trong queue
 * này đến khi được worker của physical shard chứa vShard đó consume.
 */
public final class VirtualShard {

  private final int shardId;
  private final int capacity;
  private final BlockingQueue<ZeebeExportedRecord> queue;
  private final AtomicLong totalEnqueued = new AtomicLong();
  private final AtomicLong totalDequeued = new AtomicLong();
  private final AtomicInteger currentSize = new AtomicInteger();
  private volatile Instant lastActivityAt;

  public VirtualShard(int shardId, int capacity) {
    if (shardId < 0) {
      throw new IllegalArgumentException("shardId must be non-negative");
    }
    if (capacity <= 0) {
      throw new IllegalArgumentException("capacity must be positive");
    }
    this.shardId = shardId;
    this.capacity = capacity;
    this.queue = new ArrayBlockingQueue<>(capacity);
    this.lastActivityAt = Instant.now();
  }

  public int shardId() {
    return shardId;
  }

  public int capacity() {
    return capacity;
  }

  public BlockingQueue<ZeebeExportedRecord> queue() {
    return queue;
  }

  /**
   * Cố gắng enqueue record.
   *
   * @return true nếu thành công, false nếu queue đầy.
   */
  public boolean offer(ZeebeExportedRecord record) {
    boolean offered = queue.offer(record);
    if (offered) {
      totalEnqueued.incrementAndGet();
      currentSize.incrementAndGet();
      lastActivityAt = Instant.now();
    }
    return offered;
  }

  /** Poll record với timeout. */
  public ZeebeExportedRecord poll(long timeout, TimeUnit unit) throws InterruptedException {
    ZeebeExportedRecord r = queue.poll(timeout, unit);
    if (r != null) {
      totalDequeued.incrementAndGet();
      currentSize.decrementAndGet();
      lastActivityAt = Instant.now();
    }
    return r;
  }

  /** Drain tối đa {@code maxCount} record vào list. */
  public int drainTo(List<ZeebeExportedRecord> sink, int maxCount) {
    int drained = queue.drainTo(sink, maxCount);
    if (drained > 0) {
      totalDequeued.addAndGet(drained);
      currentSize.addAndGet(-drained);
      lastActivityAt = Instant.now();
    }
    return drained;
  }

  public int size() {
    return currentSize.get();
  }

  public boolean isEmpty() {
    return queue.isEmpty();
  }

  public long totalEnqueued() {
    return totalEnqueued.get();
  }

  public long totalDequeued() {
    return totalDequeued.get();
  }

  public Instant lastActivityAt() {
    return lastActivityAt;
  }

  public int remainingCapacity() {
    return queue.remainingCapacity();
  }
}
