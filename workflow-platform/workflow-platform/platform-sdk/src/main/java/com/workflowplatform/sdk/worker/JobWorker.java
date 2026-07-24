package com.workflowplatform.sdk.worker;

/**
 * A managed worker that fetches jobs from the Platform and dispatches
 * them to a handler (US-053).
 *
 * <p>
 * Obtained from {@link JobWorkerBuilder#open()}. The typical
 * lifecycle is:
 * 
 * <pre>
 * JobWorker worker = client.newJobWorker()
 *         .topic("payment-process")
 *         .handler(job -&gt; JobResult.complete())
 *         .open();
 *
 * // Application runs — worker is fetching and handling.
 *
 * worker.close(); // Graceful shutdown (US-066).
 * </pre>
 *
 * <p>
 * Instances are safe to share across threads but a single worker is
 * expected to be started and closed at most once. Re-open by building
 * a fresh one.
 */
public interface JobWorker extends AutoCloseable {

    /**
     * Returns true if the fetch loop is currently running (started and
     * not yet closed).
     */
    boolean isRunning();

    /**
     * Triggers graceful shutdown as described by
     * {@code GracefulShutdown} (US-066). Blocks until the four phases
     * finish or the total shutdown budget elapses.
     *
     * <p>
     * Idempotent — calling close() twice is safe.
     */
    @Override
    void close();
}