package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.jctools.queues.MpscBlockingConsumerArrayQueue;

/**
 * Virtual shard — khe cắm logic CỐ ĐỊNH, không đổi runtime.
 *
 * <p>Số lượng vShard cố định (1024) vì đó là cơ sở cho hash routing: một {@code
 * processInstanceKey} luôn map vào cùng một vShard.
 *
 * <p>Mỗi vShard có queue riêng. Record chờ trong queue
 * này đến khi worker của physical shard chứa vShard đó consume.
 */
public final class VirtualShard {

    private final int shardId;
    private final int capacity;
    private final MpscBlockingConsumerArrayQueue<ZeebeExportedRecord> queue;
    private final AtomicLong totalEnqueued = new AtomicLong();
    private final AtomicLong totalDequeued = new AtomicLong();
    private volatile Instant lastActivityAt;

    public VirtualShard(int shardId, int capacity) {
        if (shardId < 0) {
            throw new IllegalArgumentException("shardId phải không âm, hiện tại: " + shardId);
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity phải dương, hiện tại: " + capacity);
        }
        this.shardId = shardId;
        // JCTools yêu cầu capacity là power of 2
        this.capacity = roundUpToPowerOfTwo(capacity);
        this.queue = new MpscBlockingConsumerArrayQueue<>(this.capacity);
        this.lastActivityAt = Instant.now();
    }

    public int shardId() {
        return shardId;
    }

    /** Capacity thực tế của queue (sau khi làm tròn lên power of 2). */
    public int capacity() {
        return capacity;
    }

    /** Cố gắng enqueue record. */
    public boolean offer(ZeebeExportedRecord record) {
        boolean offered = queue.offer(record);
        if (offered) {
            totalEnqueued.incrementAndGet();
            lastActivityAt = Instant.now();
        }
        return offered;
    }

    /**
     * Poll blocking — JCTools consumer-blocking semantics.
     *
     * <p>Chỉ gọi từ pShard thread (single-consumer).
     */
    public ZeebeExportedRecord poll(long timeout, TimeUnit unit) throws InterruptedException {
        ZeebeExportedRecord r = queue.poll(timeout, unit);
        if (r != null) {
            totalDequeued.incrementAndGet();
            lastActivityAt = Instant.now();
        }
        return r;
    }

    /**
     * Drain tối đa {@code maxCount} record.
     *
     * <p>Dùng {@code relaxedPoll()} thay vì {@code poll()} để tránh chi phí volatile read khi đã biết
     * queue có sẵn phần tử.
     *
     * <p>Chỉ gọi từ pShard thread (single-consumer).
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

    /**
     * Làm tròn lên lũy thừa 2 nhỏ nhất {@code >= v}.
     *
     * <p>Ví dụ: 1 → 1, 8 → 8, 9 → 16, 10000 → 16384.
     */
    private static int roundUpToPowerOfTwo(int v) {
        int highest = Integer.highestOneBit(v);
        return (v == highest) ? highest : highest << 1;
    }
}