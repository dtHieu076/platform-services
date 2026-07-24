package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.workflowplatform.sdk.dto.heartbeat.HeartbeatRequest;
import com.workflowplatform.sdk.dto.heartbeat.HeartbeatResponse;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Sends periodic heartbeats to the Platform (US-048).
 *
 * <p>
 * Serves two purposes on every tick:
 * <ol>
 * <li>refresh the worker's TTL in the Platform's Redis registry so
 * the connection status stays "online";</li>
 * <li>ask the Platform to extend the lock deadline of every job
 * currently being processed by the local thread pool. The set of
 * active job keys is sourced from {@link JobDispatcher}.</li>
 * </ol>
 *
 * <p>
 * Failures are logged and swallowed — a single missed heartbeat is
 * not fatal. Repeated failures are surfaced by
 * {@link CircuitBreaker#recordFailure()} shared with {@link FetchLoop}.
 *
 * <p>
 * Runs on a single-threaded {@link ScheduledExecutorService}; safe
 * to concurrently call {@link #start()} / {@link #stop()} once each.
 */
public final class HeartbeatLoop {

    private static final Logger LOG = LoggerFactory.getLogger(HeartbeatLoop.class);

    /** Default heartbeat interval — matches the platform's 60s TTL / 2. */
    public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(30);

    private final WorkerConfig config;
    private final HeartbeatOperations heartbeatOps;
    private final JobDispatcher dispatcher;
    private final CircuitBreaker circuit;
    private final Duration interval;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> future;

    public HeartbeatLoop(WorkerConfig config,
            HeartbeatOperations heartbeatOps,
            JobDispatcher dispatcher,
            CircuitBreaker circuit) {
        this(config, heartbeatOps, dispatcher, circuit, DEFAULT_INTERVAL);
    }

    public HeartbeatLoop(WorkerConfig config,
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

    /**
     * Starts scheduling heartbeats. First tick fires after {@code interval},
     * subsequent ticks every {@code interval} thereafter. Idempotent.
     */
    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sdk-heartbeat-" + config.getWorkerId());
            t.setDaemon(false);
            return t;
        });
        future = scheduler.scheduleAtFixedRate(
                this::tick,
                interval.toMillis(),
                interval.toMillis(),
                TimeUnit.MILLISECONDS);
        LOG.info("worker={} — heartbeat loop started (interval={})",
                config.getWorkerId(), interval);
    }

    /**
     * Signals the loop to stop and shuts down the scheduler. Blocks up
     * to 5 seconds waiting for the currently-running tick (if any) to
     * finish.
     */
    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        LOG.info("worker={} — heartbeat loop stop requested", config.getWorkerId());
        if (future != null) {
            future.cancel(false);
        }
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                scheduler.shutdownNow();
            }
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    // -----------------------------------------------------------------
    // The tick
    // -----------------------------------------------------------------

    private void tick() {
        Set<Long> active = dispatcher.getActiveJobKeys();
        try {
            HeartbeatRequest request = HeartbeatRequest.builder()
                    .workerId(config.getWorkerId())
                    .activeJobKeys(List.copyOf(active))
                    .build();
            HeartbeatResponse response = heartbeatOps.send(request);
            circuit.recordSuccess();

            if (Boolean.TRUE.equals(response.getRequiresReregister())) {
                LOG.warn("worker={} — Platform indicates re-registration required "
                        + "(worker registry TTL expired). Fetch loop will re-register on next fetch.",
                        config.getWorkerId());
            }
            LOG.debug("worker={} — heartbeat OK (activeJobs={}, extended={})",
                    config.getWorkerId(),
                    active.size(),
                    response.getExtendedDeadlinesCount());

        } catch (PlatformAuthException authEx) {
            // Auth failure is terminal for the fetch loop too. Don't
            // touch running here — FetchLoop's own error path handles it.
            LOG.error("worker={} — heartbeat authentication failed", config.getWorkerId(), authEx);
            circuit.recordFailure();

        } catch (PlatformException ex) {
            LOG.warn("worker={} — heartbeat failed: {}", config.getWorkerId(), ex.getMessage());
            circuit.recordFailure();

        } catch (RuntimeException ex) {
            // Defensive: never let a thrown exception kill the scheduled
            // task (scheduleAtFixedRate silently stops on uncaught throws).
            LOG.error("worker={} — unexpected error in heartbeat tick", config.getWorkerId(), ex);
            circuit.recordFailure();
        }
    }
}