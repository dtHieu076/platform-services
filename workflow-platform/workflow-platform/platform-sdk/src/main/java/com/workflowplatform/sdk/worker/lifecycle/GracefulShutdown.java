package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.client.job.JobOperations;
import com.workflowplatform.sdk.dto.job.FailJobRequest;
import com.workflowplatform.sdk.worker.config.ShutdownConfig;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.api.JobSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Orchestrates the four-phase graceful shutdown of a running worker
 * (US-066):
 * <ol>
 * <li><b>Phase 1 — Stop accepting.</b> Tell the fetch loop to exit at
 * the next cycle boundary.</li>
 * <li><b>Phase 2 — Drain.</b> Wait up to
 * {@link ShutdownConfig#getDrainTimeout()} for in-flight handlers
 * to finish naturally, letting them report their results
 * normally.</li>
 * <li><b>Phase 3 — Force fail remaining.</b> If any jobs are still
 * running past the drain window, call {@code fail(retries=0-decrement)}
 * on them so the Platform releases the locks; jobs will be
 * re-issued to another worker (handlers MUST be idempotent per
 * BR-032).</li>
 * <li><b>Phase 4 — Cleanup.</b> Shut down the heartbeat scheduler and
 * the thread pool.</li>
 * </ol>
 *
 * <p>
 * Total budget is capped by
 * {@link ShutdownConfig#totalBudget()}; if the caller (e.g. Kubernetes)
 * sends SIGKILL before that, the JVM dies mid-phase and idempotency of
 * handlers protects data integrity.
 *
 * <p>
 * Not thread-safe — invoke {@link #execute()} exactly once per
 * worker.
 */
public final class GracefulShutdown {

    private static final Logger LOG = LoggerFactory.getLogger(GracefulShutdown.class);

    private final WorkerConfig workerConfig;
    private final ShutdownConfig shutdownConfig;
    private final HeartbeatLoop heartbeatLoop;
    private final JobDispatcher dispatcher;
    private final ThreadPoolManager pool;
    private final JobOperations jobOps;
    private final JobSource jobSource;

    public GracefulShutdown(WorkerConfig workerConfig,
            ShutdownConfig shutdownConfig,
            JobSource jobSource,
            HeartbeatLoop heartbeatLoop,
            JobDispatcher dispatcher,
            ThreadPoolManager pool,
            JobOperations jobOps) {
        this.workerConfig = Objects.requireNonNull(workerConfig);
        this.shutdownConfig = Objects.requireNonNull(shutdownConfig);
        this.jobSource = Objects.requireNonNull(jobSource);
        this.heartbeatLoop = Objects.requireNonNull(heartbeatLoop);
        this.dispatcher = Objects.requireNonNull(dispatcher);
        this.pool = Objects.requireNonNull(pool);
        this.jobOps = Objects.requireNonNull(jobOps);
    }

    // -----------------------------------------------------------------
    // Public entry point
    // -----------------------------------------------------------------

    /**
     * Runs the four phases in sequence. Returns after cleanup completes
     * or the total budget is exceeded.
     */
    public void execute() {
        String workerId = workerConfig.getWorkerId();
        Instant startedAt = Instant.now();
        LOG.info("worker={} — graceful shutdown INITIATED (budget={})",
                workerId, shutdownConfig.totalBudget());

        phase1_stopAccepting();
        boolean drainedCleanly = phase2_drain();
        if (!drainedCleanly) {
            phase3_forceFailRemaining();
        }
        phase4_cleanup();

        Duration elapsed = Duration.between(startedAt, Instant.now());
        LOG.info("worker={} — graceful shutdown COMPLETED (elapsed={})", workerId, elapsed);
    }

    // -----------------------------------------------------------------
    // Phase 1
    // -----------------------------------------------------------------

    private void phase1_stopAccepting() {
        LOG.info("worker={} — Phase 1: stop accepting new jobs", workerConfig.getWorkerId());
        jobSource.stop();
        try {
            jobSource.awaitStop(Duration.ofSeconds(5));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    // -----------------------------------------------------------------
    // Phase 2
    // -----------------------------------------------------------------

    /**
     * Waits for in-flight handlers to finish naturally. Returns true if
     * the pool drained within {@link ShutdownConfig#getDrainTimeout()}.
     */
    private boolean phase2_drain() {
        Duration budget = shutdownConfig.getDrainTimeout();
        int initialActive = pool.getActiveJobs();
        LOG.info("worker={} — Phase 2: draining {} in-flight job(s), budget={}",
                workerConfig.getWorkerId(), initialActive, budget);

        pool.initiateShutdown();
        try {
            boolean terminated = pool.awaitTermination(budget.toMillis(), TimeUnit.MILLISECONDS);
            if (terminated) {
                LOG.info("worker={} — Phase 2: all jobs completed gracefully",
                        workerConfig.getWorkerId());
            } else {
                LOG.warn("worker={} — Phase 2: drain window expired with {} job(s) still running",
                        workerConfig.getWorkerId(), pool.getActiveJobs());
            }
            return terminated;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            LOG.warn("worker={} — Phase 2: interrupted during drain", workerConfig.getWorkerId());
            return false;
        }
    }

    // -----------------------------------------------------------------
    // Phase 3
    // -----------------------------------------------------------------

    private void phase3_forceFailRemaining() {
        Set<Long> stillRunning = new HashSet<>(dispatcher.getActiveJobKeys());
        if (stillRunning.isEmpty()) {
            return;
        }
        Duration budget = shutdownConfig.getReportTimeout();
        LOG.warn("worker={} — Phase 3: force-failing {} stuck job(s) (budget={})",
                workerConfig.getWorkerId(), stillRunning.size(), budget);

        Instant deadline = Instant.now().plus(budget);
        int failed = 0;
        int failedReport = 0;

        for (Long jobKey : stillRunning) {
            if (Instant.now().isAfter(deadline)) {
                LOG.warn("worker={} — Phase 3: budget exhausted, {} job(s) not force-failed",
                        workerConfig.getWorkerId(),
                        stillRunning.size() - failed - failedReport);
                break;
            }
            try {
                jobOps.fail(jobKey, FailJobRequest.builder()
                        .workerId(workerConfig.getWorkerId())
                        .errorMessage("Worker shutting down — job will be re-issued")
                        .build());
                failed++;
            } catch (PlatformException ex) {
                failedReport++;
                LOG.warn("worker={} — Phase 3: could not fail jobKey={}: {}",
                        workerConfig.getWorkerId(), jobKey, ex.getMessage());
            }
        }
        LOG.info("worker={} — Phase 3: force-failed={}, report-errors={}",
                workerConfig.getWorkerId(), failed, failedReport);

        // Now force the pool to actually stop.
        pool.forceShutdown();
    }

    // -----------------------------------------------------------------
    // Phase 4
    // -----------------------------------------------------------------

    private void phase4_cleanup() {
        LOG.info("worker={} — Phase 4: cleanup", workerConfig.getWorkerId());
        heartbeatLoop.stop();
        // Pool is already shut down by Phase 2 (initiateShutdown) or
        // Phase 3 (forceShutdown), but call again defensively — it's
        // idempotent.
        pool.forceShutdown();
    }
}