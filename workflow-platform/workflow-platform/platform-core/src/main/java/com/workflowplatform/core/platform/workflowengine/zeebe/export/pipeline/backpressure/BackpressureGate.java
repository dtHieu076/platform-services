package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Cổng vào pipeline — giới hạn tổng số record "inflight" (đã append WAL, chưa checkpoint).
 */
@Component
public class BackpressureGate {

    private static final Logger LOG = LoggerFactory.getLogger(BackpressureGate.class);

    private final BackpressureConfig config;
    private final BackpressureConfig.Policy policy;
    private final DemandTracker tracker = new DemandTracker();

    public BackpressureGate(BackpressureConfig config) {
        this.config = config;
        this.policy = config.rejectPolicy(); // cache — không đọc lại mỗi lần acquire
        LOG.info(
                "backpressure_gate_initialized maxInflight={} policy={} blockTimeoutMs={}",
                config.maxInflightRecords(),
                this.policy,
                config.blockTimeoutMs());
    }

    /**
     * Reserve {@code count} slot.
     *
     * @param count số record cần reserve; {@code <= 0} là no-op.
     * @throws BackpressureRejectedException nếu REJECT, hoặc BLOCK hết timeout / bị interrupt.
     */
    public void acquire(long count) {
        if (count <= 0L)
            return;
        switch (policy) {
            case REJECT -> tryAcquireOrReject(count);
            case BLOCK -> tryAcquireOrBlock(count);
        }
    }

    /**
     * Release {@code count} slot về pool.
     *
     * @param count số slot cần trả; {@code <= 0} là no-op.
     */
    public void release(long count) {
        if (count <= 0L)
            return;
        tracker.release(count);
    }

    public long currentInflight() {
        return tracker.currentInflight();
    }

    public long maxInflight() {
        return config.maxInflightRecords();
    }

    // ============================================================
    // STRATEGIES
    // ============================================================

    /** REJECT — một lần thử duy nhất, fail-fast. */
    private void tryAcquireOrReject(long count) {
        if (tracker.tryReserve(count, config.maxInflightRecords())) {
            return;
        }
        long cur = tracker.currentInflight();
        LOG.warn(
                "backpressure_rejected inflight={} max={} requested={}",
                cur, config.maxInflightRecords(), count);
        throw new BackpressureRejectedException(cur, config.maxInflightRecords(), count);
    }

    /** BLOCK — chờ tối đa {@code blockTimeoutMs}, wake ngay khi có slot. */
    private void tryAcquireOrBlock(long count) {
        long timeoutNanos = TimeUnit.MILLISECONDS.toNanos(config.blockTimeoutMs());
        boolean acquired;
        try {
            acquired = tracker.tryReserveBlocking(count, config.maxInflightRecords(), timeoutNanos);
        } catch (InterruptedException e) {
            // Giữ interrupt flag để caller phía trên biết thread bị ngắt (Spring shutdown, v.v.)
            Thread.currentThread().interrupt();
            long cur = tracker.currentInflight();
            LOG.warn(
                    "backpressure_block_interrupted inflight={} max={} requested={}",
                    cur, config.maxInflightRecords(), count);
            throw new BackpressureRejectedException(cur, config.maxInflightRecords(), count);
        }
        if (acquired) {
            return;
        }
        long cur = tracker.currentInflight();
        LOG.warn(
                "backpressure_block_timeout inflight={} max={} requested={} timeoutMs={}",
                cur, config.maxInflightRecords(), count, config.blockTimeoutMs());
        throw new BackpressureRejectedException(cur, config.maxInflightRecords(), count);
    }

    // ============================================================
    // NESTED — DemandTracker
    // ============================================================

    /**
     * Bộ đếm inflight thread-safe, dùng {@link ReentrantLock} fair + {@link Condition} để
     * thread BLOCK park thật (không poll).
     *
     * <p><b>Tại sao không AtomicLong:</b> BLOCK cần cơ chế park/wake — AtomicLong không có
     * {@code await/signal}. Lock + Condition cung cấp cả hai, và REJECT path vẫn rất nhanh
     * (lock giữ ~vài chục ns).
     */
    private static final class DemandTracker {

        private final ReentrantLock lock = new ReentrantLock(true); // fair → không starvation
        private final Condition available = lock.newCondition();
        private long inflight = 0L;

        /** Non-blocking: trả về true nếu reserve thành công. */
        boolean tryReserve(long count, long max) {
            lock.lock();
            try {
                if (inflight + count > max)
                    return false;
                inflight += count;
                return true;
            } finally {
                lock.unlock();
            }
        }

        /**
         * Blocking: chờ đến khi có đủ slot hoặc hết {@code timeoutNanos}.
         *
         * @return true nếu reserve thành công, false nếu timeout.
         * @throws InterruptedException khi thread bị ngắt trong lúc chờ.
         */
        boolean tryReserveBlocking(long count, long max, long timeoutNanos)
                throws InterruptedException {
            lock.lock();
            try {
                long deadline = System.nanoTime() + timeoutNanos;
                while (inflight + count > max) {
                    long remaining = deadline - System.nanoTime();
                    if (remaining <= 0L)
                        return false;
                    available.awaitNanos(remaining); // park thật, wake khi release() signal
                }
                inflight += count;
                return true;
            } finally {
                lock.unlock();
            }
        }

        /** Trả slot + đánh thức mọi thread đang chờ. Over-release bị log ERROR + clamp 0. */
        void release(long count) {
            lock.lock();
            try {
                long before = inflight;
                inflight = Math.max(0L, inflight - count);
                if (before < count) {
                    LOG.error(
                            "backpressure_over_release before={} released={} clampedTo={}",
                            before, count, inflight);
                }
                available.signalAll();
            } finally {
                lock.unlock();
            }
        }

        long currentInflight() {
            lock.lock();
            try {
                return inflight;
            } finally {
                lock.unlock();
            }
        }
    }

    // ============================================================
    // NESTED — Exception
    // ============================================================

    /**
     * Ném khi pipeline không thể nhận thêm record. Controller map thành HTTP 503 + Retry-After để
     * Zeebe Exporter tự backoff và retry.
     */
    public static final class BackpressureRejectedException extends RuntimeException {

        private final long currentInflight;
        private final long maxInflight;
        private final long requested;

        public BackpressureRejectedException(
                long currentInflight, long maxInflight, long requested) {
            super(
                    "Backpressure rejected: inflight="
                            + currentInflight
                            + " max="
                            + maxInflight
                            + " requested="
                            + requested);
            this.currentInflight = currentInflight;
            this.maxInflight = maxInflight;
            this.requested = requested;
        }

        public long currentInflight() {
            return currentInflight;
        }

        public long maxInflight() {
            return maxInflight;
        }

        public long requested() {
            return requested;
        }
    }
}