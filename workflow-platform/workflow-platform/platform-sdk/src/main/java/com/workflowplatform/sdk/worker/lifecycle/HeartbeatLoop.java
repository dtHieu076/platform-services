package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scheduled executor chạy mỗi 30s. Mỗi tick: lấy dispatcher.getActiveJobKeys() → gọi
 * jobStream.reportHeartbeat(keys). Log lỗi không throw.
 */
public final class HeartbeatLoop {

  private static final Logger LOG = LoggerFactory.getLogger(HeartbeatLoop.class);

  public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(30);

  private final WorkerConfig config;
  private final JobStream jobStream;
  private final JobDispatcher dispatcher;
  private final CircuitBreaker circuit;
  private final Duration interval;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private ScheduledExecutorService scheduler;
  private ScheduledFuture<?> future;
  private final SessionStateTracker sessionTracker;

  public HeartbeatLoop(
      WorkerConfig config,
      JobStream jobStream,
      JobDispatcher dispatcher,
      CircuitBreaker circuit,
      SessionStateTracker sessionTracker) {
    this(config, jobStream, dispatcher, circuit, DEFAULT_INTERVAL, sessionTracker);
  }

  public HeartbeatLoop(
      WorkerConfig config,
      JobStream jobStream,
      JobDispatcher dispatcher,
      CircuitBreaker circuit,
      Duration interval,
      SessionStateTracker sessionTracker) {
    this.config = Objects.requireNonNull(config, "config");
    this.jobStream = Objects.requireNonNull(jobStream, "jobStream");
    this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    this.circuit = Objects.requireNonNull(circuit, "circuit");
    this.interval = Objects.requireNonNull(interval, "interval");
    this.sessionTracker = Objects.requireNonNull(sessionTracker, "sessionTracker");
    if (interval.isNegative() || interval.isZero()) {
      throw new IllegalArgumentException("interval must be positive");
    }
  }

  // -----------------------------------------------------------------
  // Lifecycle
  // -----------------------------------------------------------------

  public void start() {
    if (!running.compareAndSet(false, true)) {
      LOG.debug(
          "heartbeat_loop_start_skipped workerId={}" + " reason=already_running",
          config.getWorkerId());
      return;
    }

    scheduler =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              Thread thread = new Thread(runnable, "sdk-heartbeat-" + config.getWorkerId());

              thread.setDaemon(false);
              return thread;
            });

    future =
        scheduler.scheduleAtFixedRate(
            this::tick, interval.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);

    LOG.info(
        "heartbeat_loop_started workerId={} intervalMs={}" + " jobTimeoutMs={} firstTickDelayMs={}",
        config.getWorkerId(),
        interval.toMillis(),
        config.getJobTimeoutMs(),
        interval.toMillis());

    if (interval.toMillis() >= config.getJobTimeoutMs()) {
      LOG.warn(
          "heartbeat_schedule_risk workerId={}"
              + " heartbeatIntervalMs={} jobTimeoutMs={}"
              + " reason=first_tick_not_before_job_timeout",
          config.getWorkerId(),
          interval.toMillis(),
          config.getJobTimeoutMs());
    }
  }

  public void stop() {
    if (!running.compareAndSet(true, false)) {
      LOG.debug(
          "heartbeat_loop_stop_skipped workerId={}" + " reason=not_running", config.getWorkerId());
      return;
    }

    LOG.info(
        "heartbeat_loop_stop_requested workerId={}" + " activeJobCount={} activeJobKeys={}",
        config.getWorkerId(),
        dispatcher.getActiveJobKeys().size(),
        sortedJobKeys(dispatcher.getActiveJobKeys()));

    if (future != null) {
      future.cancel(false);
    }

    if (scheduler != null) {
      scheduler.shutdown();

      try {
        if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
          LOG.warn(
              "heartbeat_loop_force_shutdown workerId={}" + " reason=termination_timeout",
              config.getWorkerId());

          scheduler.shutdownNow();
        }
      } catch (InterruptedException interruptedException) {
        Thread.currentThread().interrupt();
        scheduler.shutdownNow();

        LOG.warn(
            "heartbeat_loop_stop_interrupted workerId={}",
            config.getWorkerId(),
            interruptedException);
      }
    }

    LOG.info("heartbeat_loop_stopped workerId={}", config.getWorkerId());
  }

  public boolean isRunning() {
    return running.get();
  }

  // -----------------------------------------------------------------
  // Tick
  // -----------------------------------------------------------------

  private void tick() {
    Set<Long> activeSnapshot = dispatcher.getActiveJobKeys();
    List<Long> activeJobKeys = sortedJobKeys(activeSnapshot);
    long startedAtNanos = System.nanoTime();
    int capacity = dispatcher.availableCapacity();

    SessionStateTracker.Snapshot snapshot = sessionTracker.snapshot();

    try {
      jobStream.reportHeartbeatFull(
          activeJobKeys,
          snapshot.ackLatencyMs(),
          snapshot.consecutiveHeartbeatMisses(),
          snapshot.connectionState());
      jobStream.reportCapacity(capacity);
      if (jobStream.isRunning()) {
        circuit.recordSuccess();
      }

      LOG.info(
          "heartbeat_sent workerId={} activeJobCount={} activeJobKeys={} capacityReported={} "
              + "ackLatencyMs={} connectionState={} elapsedMs={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          activeJobKeys,
          capacity,
          snapshot.ackLatencyMs(),
          snapshot.connectionState(),
          elapsedMillis(startedAtNanos));
    } catch (RuntimeException e) {
      circuit.recordFailure();
      LOG.warn(
          "heartbeat_failed workerId={} activeJobCount={} elapsedMs={} errorType={}"
              + " errorMessage={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          elapsedMillis(startedAtNanos),
          e.getClass().getSimpleName(),
          e.getMessage(),
          e);
    }
  }

  // -----------------------------------------------------------------
  // Diagnostic helpers
  // -----------------------------------------------------------------

  private static List<Long> sortedJobKeys(Set<Long> jobKeys) {
    if (jobKeys == null || jobKeys.isEmpty()) {
      return List.of();
    }

    List<Long> sorted = new ArrayList<>(jobKeys);
    sorted.removeIf(Objects::isNull);
    Collections.sort(sorted);

    return List.copyOf(sorted);
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
