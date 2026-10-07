package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.workflowplatform.sdk.dto.heartbeat.HeartbeatRequest;
import com.workflowplatform.sdk.dto.heartbeat.HeartbeatResponse;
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
 * Sends periodic heartbeats to the Platform.
 *
 * <p>The active-job list is supplied by {@link JobDispatcher}. The heartbeat response is logged as
 * the Platform-reported result only. It must not be interpreted as proof that Zeebe extended a job
 * lock unless the Platform adapter actually performs that operation.
 */
public final class HeartbeatLoop {

  private static final Logger LOG = LoggerFactory.getLogger(HeartbeatLoop.class);

  public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(30);

  private final WorkerConfig config;
  private final HeartbeatOperations heartbeatOps;
  private final JobDispatcher dispatcher;
  private final CircuitBreaker circuit;
  private final Duration interval;
  private final AtomicBoolean running = new AtomicBoolean(false);

  private ScheduledExecutorService scheduler;
  private ScheduledFuture<?> future;

  public HeartbeatLoop(
      WorkerConfig config,
      HeartbeatOperations heartbeatOps,
      JobDispatcher dispatcher,
      CircuitBreaker circuit) {

    this(config, heartbeatOps, dispatcher, circuit, DEFAULT_INTERVAL);
  }

  public HeartbeatLoop(
      WorkerConfig config,
      HeartbeatOperations heartbeatOps,
      JobDispatcher dispatcher,
      CircuitBreaker circuit,
      Duration interval) {

    this.config = Objects.requireNonNull(config);
    this.heartbeatOps = Objects.requireNonNull(heartbeatOps);
    this.dispatcher = Objects.requireNonNull(dispatcher);
    this.circuit = Objects.requireNonNull(circuit);
    this.interval = Objects.requireNonNull(interval);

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

    LOG.info(
        "heartbeat_request_started workerId={} activeJobCount={}"
            + " activeJobKeys={} intervalMs={} jobTimeoutMs={}",
        config.getWorkerId(),
        activeJobKeys.size(),
        activeJobKeys,
        interval.toMillis(),
        config.getJobTimeoutMs());

    try {
      HeartbeatRequest request =
          HeartbeatRequest.builder()
              .workerId(config.getWorkerId())
              .activeJobKeys(activeJobKeys)
              .build();

      HeartbeatResponse response = heartbeatOps.send(request);
      circuit.recordSuccess();

      if (response == null) {
        LOG.error(
            "heartbeat_response_invalid workerId={}"
                + " activeJobCount={} activeJobKeys={}"
                + " elapsedMs={} reason=null_response",
            config.getWorkerId(),
            activeJobKeys.size(),
            activeJobKeys,
            elapsedMillis(startedAtNanos));

        circuit.recordFailure();
        return;
      }

      Integer extendedCount = response.getExtendedDeadlinesCount();

      LOG.info(
          "heartbeat_request_succeeded workerId={}"
              + " activeJobCount={} activeJobKeys={}"
              + " acknowledged={} platformReportedExtendedCount={}"
              + " requiresReregister={} serverTimestamp={}"
              + " elapsedMs={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          activeJobKeys,
          response.getAcknowledged(),
          extendedCount,
          response.getRequiresReregister(),
          response.getServerTimestamp(),
          elapsedMillis(startedAtNanos));

      if (!activeJobKeys.isEmpty()
          && (extendedCount == null || extendedCount.intValue() != activeJobKeys.size())) {

        LOG.warn(
            "heartbeat_deadline_extension_count_mismatch workerId={}"
                + " requestedCount={} platformReportedExtendedCount={}"
                + " activeJobKeys={}",
            config.getWorkerId(),
            activeJobKeys.size(),
            extendedCount,
            activeJobKeys);
      }

      if (Boolean.TRUE.equals(response.getRequiresReregister())) {
        LOG.warn(
            "heartbeat_reregistration_required workerId={}" + " activeJobCount={} activeJobKeys={}",
            config.getWorkerId(),
            activeJobKeys.size(),
            activeJobKeys);
      }
    } catch (PlatformAuthException authException) {
      LOG.error(
          "heartbeat_request_failed workerId={}"
              + " activeJobCount={} activeJobKeys={}"
              + " elapsedMs={} httpStatus={} errorCode={}"
              + " errorType={} errorMessage={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          activeJobKeys,
          elapsedMillis(startedAtNanos),
          authException.getHttpStatus(),
          authException.getErrorCode(),
          authException.getClass().getSimpleName(),
          authException.getMessage(),
          authException);

      circuit.recordFailure();
    } catch (PlatformException platformException) {
      LOG.warn(
          "heartbeat_request_failed workerId={}"
              + " activeJobCount={} activeJobKeys={}"
              + " elapsedMs={} httpStatus={} errorCode={}"
              + " errorType={} errorMessage={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          activeJobKeys,
          elapsedMillis(startedAtNanos),
          platformException.getHttpStatus(),
          platformException.getErrorCode(),
          platformException.getClass().getSimpleName(),
          platformException.getMessage(),
          platformException);

      circuit.recordFailure();
    } catch (RuntimeException runtimeException) {
      LOG.error(
          "heartbeat_tick_unexpected_failure workerId={}"
              + " activeJobCount={} activeJobKeys={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          config.getWorkerId(),
          activeJobKeys.size(),
          activeJobKeys,
          elapsedMillis(startedAtNanos),
          runtimeException.getClass().getSimpleName(),
          runtimeException.getMessage(),
          runtimeException);

      circuit.recordFailure();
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
