package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.worker.config.ShutdownConfig;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Orchestrate 4 phase shutdown: (1) jobStream.stop(); (2) pool.initiateShutdown() + wait
 * drainTimeout; (3) nếu còn job, force-fail qua jobStream.reportFail(...) + pool.forceShutdown();
 * (4) heartbeatLoop.stop().
 */
public final class GracefulShutdown {

  private static final Logger LOG = LoggerFactory.getLogger(GracefulShutdown.class);

  private final WorkerConfig workerConfig;
  private final ShutdownConfig shutdownConfig;
  private final JobStream jobStream;
  private final HeartbeatLoop heartbeatLoop;
  private final JobDispatcher dispatcher;
  private final ThreadPoolManager pool;

  public GracefulShutdown(
      WorkerConfig workerConfig,
      ShutdownConfig shutdownConfig,
      JobStream jobStream,
      HeartbeatLoop heartbeatLoop,
      JobDispatcher dispatcher,
      ThreadPoolManager pool) {
    this.workerConfig = Objects.requireNonNull(workerConfig);
    this.shutdownConfig = Objects.requireNonNull(shutdownConfig);
    this.jobStream = Objects.requireNonNull(jobStream);
    this.heartbeatLoop = Objects.requireNonNull(heartbeatLoop);
    this.dispatcher = Objects.requireNonNull(dispatcher);
    this.pool = Objects.requireNonNull(pool);
  }

  public void execute() {
    String workerId = workerConfig.getWorkerId();
    Instant startedAt = Instant.now();
    LOG.info(
        "worker={} — graceful shutdown INITIATED (budget={})",
        workerId,
        shutdownConfig.totalBudget());

    phase1_stopAccepting();
    boolean drainedCleanly = phase2_drain();
    if (!drainedCleanly) {
      phase3_forceFailRemaining();
    }
    phase4_cleanup();

    Duration elapsed = Duration.between(startedAt, Instant.now());
    LOG.info("worker={} — graceful shutdown COMPLETED (elapsed={})", workerId, elapsed);
  }

  private void phase1_stopAccepting() {
    LOG.info("worker={} — Phase 1: stop accepting new jobs", workerConfig.getWorkerId());
    jobStream.stop();
    try {
      jobStream.awaitStop(Duration.ofSeconds(5));
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
    }
  }

  private boolean phase2_drain() {
    Duration budget = shutdownConfig.getDrainTimeout();
    int initialActive = pool.getActiveJobs();
    LOG.info(
        "worker={} — Phase 2: draining {} in-flight job(s), budget={}",
        workerConfig.getWorkerId(),
        initialActive,
        budget);

    pool.initiateShutdown();
    try {
      boolean terminated = pool.awaitTermination(budget.toMillis(), TimeUnit.MILLISECONDS);
      if (terminated) {
        LOG.info("worker={} — Phase 2: all jobs completed gracefully", workerConfig.getWorkerId());
      } else {
        LOG.warn(
            "worker={} — Phase 2: drain window expired with {} job(s) still running",
            workerConfig.getWorkerId(),
            pool.getActiveJobs());
      }
      return terminated;
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
      LOG.warn("worker={} — Phase 2: interrupted during drain", workerConfig.getWorkerId());
      return false;
    }
  }

  private void phase3_forceFailRemaining() {
    Set<Long> stillRunning = new HashSet<>(dispatcher.getActiveJobKeys());
    if (stillRunning.isEmpty()) return;

    Duration budget = shutdownConfig.getReportTimeout();
    LOG.warn(
        "worker={} — Phase 3: force-failing {} stuck job(s) (budget={})",
        workerConfig.getWorkerId(),
        stillRunning.size(),
        budget);

    Instant deadline = Instant.now().plus(budget);
    int failed = 0;

    for (Long jobKey : stillRunning) {
      if (Instant.now().isAfter(deadline)) {
        LOG.warn(
            "worker={} — Phase 3: budget exhausted, {} job(s) not force-failed",
            workerConfig.getWorkerId(),
            stillRunning.size() - failed);
        break;
      }
      try {
        jobStream.reportFail(jobKey, "Worker shutting down — job will be re-issued", null, null);
        failed++;
      } catch (RuntimeException ex) {
        LOG.warn(
            "worker={} — Phase 3: could not fail jobKey={}: {}",
            workerConfig.getWorkerId(),
            jobKey,
            ex.getMessage());
      }
    }
    LOG.info("worker={} — Phase 3: force-failed={}", workerConfig.getWorkerId(), failed);

    pool.forceShutdown();
  }

  private void phase4_cleanup() {
    LOG.info("worker={} — Phase 4: cleanup", workerConfig.getWorkerId());
    heartbeatLoop.stop();
    pool.forceShutdown();
  }
}
