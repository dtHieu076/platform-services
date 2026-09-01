package com.workflowplatform.core.shared.application.port.out;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Technology-neutral boundary for executing work while holding a named lock.
 *
 * <p>{@code waitTime} is the maximum acquisition wait and may be zero.
 * {@code leaseTime} must be positive. A distributed provider may enforce the
 * lease through storage expiry. A local thread-owned lock cannot be safely
 * force-released by another thread, so it validates the lease but releases only
 * from the owning thread in a finally block.</p>
 */
public interface LockPort {

    <T> T executeWithLock(
            String key,
            Duration waitTime,
            Duration leaseTime,
            Supplier<T> work);

    void executeWithLock(
            String key,
            Duration waitTime,
            Duration leaseTime,
            Runnable work);

    static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("LOCK_KEY_REQUIRED");
        }
        return key.trim();
    }

    static Duration requireWaitTime(Duration waitTime) {
        Objects.requireNonNull(waitTime, "waitTime");
        if (waitTime.isNegative()) {
            throw new IllegalArgumentException("LOCK_WAIT_TIME_MUST_NOT_BE_NEGATIVE");
        }
        return waitTime;
    }

    static Duration requireLeaseTime(Duration leaseTime) {
        Objects.requireNonNull(leaseTime, "leaseTime");
        if (leaseTime.isZero() || leaseTime.isNegative()) {
            throw new IllegalArgumentException("LOCK_LEASE_TIME_MUST_BE_POSITIVE");
        }
        return leaseTime;
    }

    static <T> Supplier<T> requireWork(Supplier<T> work) {
        return Objects.requireNonNull(work, "work");
    }

    static Runnable requireWork(Runnable work) {
        return Objects.requireNonNull(work, "work");
    }
}
