package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.jctools.queues.MpscBlockingConsumerArrayQueue;

/**
 * Virtual shard — khe cắm logic cố định, không đổi runtime.
 *
 * <p>Số lượng vShard cố định (1024) vì đó là cơ sở cho hash routing: một {@code processInstanceKey}
 * luôn map vào cùng một vShard. Thay đổi vShard count sẽ rehash toàn bộ key → vi phạm ordering
 * per-instance.
 *
 * <p>Mỗi vShard có queue riêng để tách biệt backpressure giữa các instance. Record chờ trong queue
 * này đến khi được worker của physical shard chứa vShard đó consume.
 *
 * <p><b>Queue impl:</b> {@link MpscBlockingConsumerArrayQueue} của JCTools — multi-producer (nhiều
 * caller enqueue) / single-consumer (pShard thread) với khả năng park khi rỗng. Nhanh hơn {@code
 * ArrayBlockingQueue} đáng kể ở hot path nhờ giảm lock contention và cache-line padding.
 */
public final class VirtualShard {

  private final int shardId;
  private final int capacity;
  private final MpscBlockingConsumerArrayQueue<ZeebeExportedRecord> queue;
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
    // JCTools yêu cầu capacity là power of 2
    int jcCapacity = roundUpToPowerOfTwo(capacity);
    this.capacity = jcCapacity;
    this.queue = new MpscBlockingConsumerArrayQueue<>(jcCapacity);
    this.lastActivityAt = Instant.now();
  }

  public int shardId() {
    return shardId;
  }

  public int capacity() {
    return capacity;
  }

  /**
   * Queue nội bộ — chỉ expose cho internal use.
   *
   * <p><b>Cảnh báo:</b> {@code MpscBlockingConsumerArrayQueue} chỉ cho phép MỘT consumer. Mọi thao
   * tác {@code poll}/{@code drainTo}/{@code take} phải chạy trên cùng một thread (pShard thread).
   */
  public MpscBlockingConsumerArrayQueue<ZeebeExportedRecord> queue() {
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

  /**
   * Poll blocking — JCTools consumer-blocking semantics.
   *
   * <p>{@code MpscBlockingConsumerArrayQueue} chỉ cho phép MỘT consumer, và consumer này có thể
   * park khi queue rỗng. Đây chính xác là mô hình của BatchPipeline.
   */
  public ZeebeExportedRecord poll(long timeout, TimeUnit unit) throws InterruptedException {
    ZeebeExportedRecord r = queue.poll(timeout, unit);
    if (r != null) {
      totalDequeued.incrementAndGet();
      currentSize.decrementAndGet();
      lastActivityAt = Instant.now();
    }
    return r;
  }

  /**
   * Drain tối đa {@code maxCount} record.
   *
   * <p>JCTools không có {@code drainTo} với semantics giống {@code ArrayBlockingQueue} — dùng poll
   * loop với {@code relaxedPoll()} để tránh chi phí volatile read khi đã biết queue có sẵn phần tử.
   *
   * <p><b>Chỉ gọi từ pShard thread</b> (single-consumer).
   */
  public int drainTo(List<ZeebeExportedRecord> sink, int maxCount) {
    int drained = 0;
    while (drained < maxCount) {
      ZeebeExportedRecord r = queue.relaxedPoll();
      if (r == null) {
        break;
      }
      sink.add(r);
      drained++;
    }
    if (drained > 0) {
      totalDequeued.addAndGet(drained);
      currentSize.addAndGet(-drained);
      lastActivityAt = Instant.now();
    }
    return drained;
  }

  public int size() {
    return queue.size();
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

  // ============================================================
  // PRIVATE
  // ============================================================

  /** Làm tròn lên lũy thừa 2 gần nhất (yêu cầu của JCTools). */
  private static int roundUpToPowerOfTwo(int v) {
    if (v <= 0) {
      throw new IllegalArgumentException("capacity must be positive");
    }
    return Integer.highestOneBit(Math.max(1, v - 1) << 1);
  }
}
