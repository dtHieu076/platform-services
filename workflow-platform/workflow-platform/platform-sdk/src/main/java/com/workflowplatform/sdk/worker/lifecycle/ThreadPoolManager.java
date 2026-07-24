package com.workflowplatform.sdk.worker.lifecycle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Owns the worker's job-processing thread pool AND tracks the
 * client-side backpressure counter used by {@link FetchLoop} (US-068).
 *
 * <p>
 * Two responsibilities in one class because they are inseparable:
 * every submission to the thread pool must also increment the active
 * counter, and every handler exit must decrement it. Splitting them
 * makes it too easy for a future refactor to increment without
 * decrementing (or vice versa), which manifests at 3 AM as either
 * "fetch loop is stuck" or "handlers running past maxJobsActive".
 *
 * <p>
 * The counter is only ever read by {@link FetchLoop#nextFetchSize()}
 * before requesting more jobs, so approximate consistency is fine —
 * hence {@link AtomicInteger} rather than a lock.
 */
public final class ThreadPoolManager implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(ThreadPoolManager.class);

    private final String workerId;
    private final int maxJobsActive;
    private final ExecutorService executor;
    private final AtomicInteger activeJobs = new AtomicInteger(0);

    public ThreadPoolManager(String workerId, int maxJobsActive) {
        this.workerId = Objects.requireNonNull(workerId, "workerId must not be null");
        if (maxJobsActive <= 0) {
            throw new IllegalArgumentException(
                    "maxJobsActive must be positive, got: " + maxJobsActive);
        }
        this.maxJobsActive = maxJobsActive;
        this.executor = Executors.newFixedThreadPool(maxJobsActive,
                namingFactory("sdk-worker-" + workerId));
    }

    // -----------------------------------------------------------------
    // Backpressure counter
    // -----------------------------------------------------------------

    public int getActiveJobs() {
        return activeJobs.get();
    }

    public int getMaxJobsActive() {
        return maxJobsActive;
    }

    /**
     * Number of jobs the fetch loop should request on the next fetch.
     * Returns 0 when the pool is fully saturated — the caller is
     * expected to skip the fetch cycle in that case (US-068).
     */
    public int availableCapacity() {
        int active = activeJobs.get();
        return Math.max(0, maxJobsActive - active);
    }

    // -----------------------------------------------------------------
    // Submission
    // -----------------------------------------------------------------

    /**
     * Submits a job-processing task, incrementing the active counter
     * atomically. The task itself must call {@link #jobFinished()} in a
     * {@code finally} block so the counter always drops — the
     * {@link JobDispatcher} takes care of this.
     */
    public void submit(Runnable task) {
        Objects.requireNonNull(task, "task must not be null");
        activeJobs.incrementAndGet();
        try {
            executor.submit(task);
        } catch (RuntimeException ex) {
            // Executor refused the task (e.g. RejectedExecutionException
            // after shutdown). Un-increment so we don't leak the count.
            activeJobs.decrementAndGet();
            throw ex;
        }
    }

    /**
     * Called by the job dispatcher's {@code finally} block after each
     * handler invocation. Idempotent-safe: cannot drop below zero.
     */
    public void jobFinished() {
        int after = activeJobs.decrementAndGet();
        if (after < 0) {
            // Defensive: something double-decremented. Log and heal.
            LOG.warn("worker={} — activeJobs went negative ({}); resetting to 0",
                    workerId, after);
            activeJobs.set(0);
        }
    }

    // -----------------------------------------------------------------
    // Shutdown
    // -----------------------------------------------------------------

    public ExecutorService getExecutor() {
        return executor;
    }

    /**
     * Signals the executor to stop accepting new tasks but lets running
     * ones finish. Non-blocking — see
     * {@link #awaitTermination(long, TimeUnit)} to actually wait.
     */
    public void initiateShutdown() {
        executor.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return executor.awaitTermination(timeout, unit);
    }

    /**
     * Cancels remaining tasks with {@code interrupt()}. Called by
     * {@link GracefulShutdown} once the drain window expires.
     */
    public void forceShutdown() {
        executor.shutdownNow();
    }

    @Override
    public void close() {
        // Best-effort convenience — GracefulShutdown drives the real
        // sequencing in production paths.
        if (!executor.isShutdown()) {
            executor.shutdownNow();
        }
    }

    // -----------------------------------------------------------------
    // Thread naming
    // -----------------------------------------------------------------

    private static ThreadFactory namingFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger(1);
        return runnable -> {
            Thread t = new Thread(runnable, prefix + "-" + counter.getAndIncrement());
            t.setDaemon(false);
            return t;
        };
    }
}