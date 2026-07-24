package com.workflowplatform.core.infrastructure.redis.ratelimit;

/** Token-bucket based rate limiter used to enforce per-service throughput/concurrency limits (UC-40). */
public interface RateLimitService {

    /**
     * Attempts to acquire one permit for the given bucket key at the given
     * rate (permits per second). Returns true if the request may proceed.
     */
    boolean tryAcquire(String bucketKey, double permitsPerSecond, int burstCapacity);

    /** Returns the current number of in-flight (locked) permits tracked for a concurrency bucket. */
    long currentConcurrency(String concurrencyKey);

    /** Increments the concurrency counter, used when a job is dispatched to a worker. */
    void incrementConcurrency(String concurrencyKey);

    /** Decrements the concurrency counter, used when a job completes/fails/errors. */
    void decrementConcurrency(String concurrencyKey);
}
