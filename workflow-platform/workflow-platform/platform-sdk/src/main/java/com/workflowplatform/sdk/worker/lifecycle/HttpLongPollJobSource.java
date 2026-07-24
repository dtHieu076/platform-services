package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.Job;
import com.workflowplatform.sdk.api.JobKey;
import com.workflowplatform.sdk.api.JobSource;
import com.workflowplatform.sdk.api.VariableConverter;
import com.workflowplatform.sdk.api.exception.CircuitOpenException;
import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.client.job.JobOperations;
import com.workflowplatform.sdk.dto.job.ActivatedJob;
import com.workflowplatform.sdk.dto.job.FetchJobsRequest;
import com.workflowplatform.sdk.dto.job.FetchJobsResponse;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;
import com.workflowplatform.sdk.worker.resilience.ReconnectStrategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * {@link JobSource} implementation using Zeebe-style HTTP long-polling
 * against the Platform's {@code /sdk/jobs/fetch} endpoint (Vòng 8 Lượt 2).
 *
 * <p>
 * This class is the refactor of the previous {@code FetchLoop} — the
 * loop body, backpressure check, circuit-breaker guard and reconnect
 * strategy are unchanged; the only structural difference is that
 * activated jobs are now handed to an external {@link Consumer}
 * (typically {@code JobDispatcher::dispatch}) instead of being pushed
 * into a directly-owned dispatcher. This keeps the source concern
 * ("how do we receive Jobs?") separate from the dispatcher concern
 * ("what do we do with each Job?").
 *
 * <p>
 * Runs on a dedicated non-daemon thread. Each iteration:
 * <ol>
 * <li>Consults {@link ThreadPoolManager#availableCapacity()} — if 0,
 * skips the fetch entirely (US-068 backpressure);</li>
 * <li>Consults {@link CircuitBreaker#beforeAttempt()} — if OPEN,
 * waits and retries;</li>
 * <li>Issues a long-polling {@code fetch} to the Platform;</li>
 * <li>On success, invokes the {@code onJobReceived} callback once
 * per returned Job;</li>
 * <li>On failure, records it against {@link ReconnectStrategy}/
 * {@link CircuitBreaker} and backs off.</li>
 * </ol>
 *
 * <p>
 * The loop only exits when {@link #stop()} is called or when an
 * unrecoverable auth failure is observed.
 */
public final class HttpLongPollJobSource implements JobSource, Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(HttpLongPollJobSource.class);

    private final WorkerConfig config;
    private final JobOperations jobOps;
    private final ThreadPoolManager pool;
    private final ReconnectStrategy reconnect;
    private final CircuitBreaker circuit;
    private final VariableConverter variableConverter;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Thread loopThread;
    private volatile Consumer<Job> onJobReceived;

    public HttpLongPollJobSource(WorkerConfig config,
            JobOperations jobOps,
            ThreadPoolManager pool,
            ReconnectStrategy reconnect,
            CircuitBreaker circuit,
            VariableConverter variableConverter) {
        this.config = Objects.requireNonNull(config);
        this.jobOps = Objects.requireNonNull(jobOps);
        this.pool = Objects.requireNonNull(pool);
        this.reconnect = Objects.requireNonNull(reconnect);
        this.circuit = Objects.requireNonNull(circuit);
        this.variableConverter = Objects.requireNonNull(variableConverter);
    }

    // -----------------------------------------------------------------
    // JobSource
    // -----------------------------------------------------------------

    @Override
    public void start(Consumer<Job> onJobReceived) {
        this.onJobReceived = Objects.requireNonNull(onJobReceived, "onJobReceived must not be null");
        if (!running.compareAndSet(false, true)) {
            return;
        }
        loopThread = new Thread(this, "sdk-fetch-" + config.getWorkerId());
        loopThread.setDaemon(false);
        loopThread.start();
        LOG.info("worker={} — HTTP long-poll source started (topics={}, maxJobsActive={})",
                config.getWorkerId(), config.getTopics(), config.getMaxJobsActive());
    }

    @Override
    public void stop() {
        running.set(false);
        LOG.info("worker={} — HTTP long-poll source stop requested", config.getWorkerId());
    }

    @Override
    public boolean awaitStop(Duration timeout) throws InterruptedException {
        Thread t = loopThread;
        if (t == null) {
            return true;
        }
        t.join(timeout.toMillis());
        return !t.isAlive();
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    // -----------------------------------------------------------------
    // The loop
    // -----------------------------------------------------------------

    @Override
    public void run() {
        while (running.get()) {
            try {
                oneIteration();
            } catch (PlatformAuthException authEx) {
                LOG.error("worker={} — authentication failed; stopping fetch loop. "
                        + "Contact platform admin to re-issue credentials.",
                        config.getWorkerId(), authEx);
                running.set(false);
            } catch (Throwable t) {
                LOG.error("worker={} — unexpected error in fetch loop iteration",
                        config.getWorkerId(), t);
                sleepUninterruptibly(config.getPollInterval());
            }
        }
        LOG.info("worker={} — HTTP long-poll source exited", config.getWorkerId());
    }

    private void oneIteration() throws PlatformAuthException {
        // Step 1: Backpressure — do we have room for any more jobs?
        int capacity = pool.availableCapacity();
        if (capacity == 0) {
            LOG.debug("worker={} — thread pool saturated ({}/{}), skipping fetch",
                    config.getWorkerId(), pool.getActiveJobs(), pool.getMaxJobsActive());
            sleepUninterruptibly(config.getPollInterval());
            return;
        }

        // Step 2: Circuit breaker
        try {
            circuit.beforeAttempt();
        } catch (CircuitOpenException ex) {
            LOG.debug("worker={} — circuit open, next probe at {}",
                    config.getWorkerId(), ex.getRetryAfter());
            sleepUntilOr(ex.getRetryAfter().toEpochMilli(), config.getPollInterval());
            return;
        }

        // Step 3: Fetch
        FetchJobsResponse response;
        try {
            response = fetch(capacity);
        } catch (PlatformAuthException authEx) {
            throw authEx;
        } catch (PlatformException ex) {
            reconnect.recordFailure();
            circuit.recordFailure();
            sleepUninterruptibly(reconnect.nextBackoff());
            return;
        }
        reconnect.recordSuccess();
        circuit.recordSuccess();

        // Step 4: Dispatch each job via callback
        List<ActivatedJob> jobs = response.getJobs();
        if (jobs == null || jobs.isEmpty()) {
            return;
        }
        LOG.debug("worker={} — fetched {} job(s)", config.getWorkerId(), jobs.size());
        for (ActivatedJob activated : jobs) {
            onJobReceived.accept(toJob(activated));
        }
    }

    private FetchJobsResponse fetch(int capacity) {
        int askFor = Math.min(capacity, config.getMaxJobsActive());
        FetchJobsRequest request = FetchJobsRequest.builder()
                .workerId(config.getWorkerId())
                .topicNames(config.getTopics())
                .maxJobs(askFor)
                .jobTimeoutMs((int) config.getJobTimeoutMs())
                .longPollMs((int) config.getLongPollTimeout().toMillis())
                .build();
        return jobOps.fetch(request);
    }

    private Job toJob(ActivatedJob a) {
        String correlationId = null;
        if (a.getVariables() != null) {
            Object v = a.getVariables().get("correlationId");
            correlationId = v == null ? null : v.toString();
        }
        return Job.builder()
                .jobKey(JobKey.of(a.getJobKey()))
                .topicName(a.getTopicName())
                .processInstanceId(a.getProcessInstanceId())
                .processKey(a.getProcessKey())
                .elementId(a.getElementId())
                .elementName(a.getElementName())
                .elementInstanceKey(a.getElementInstanceKey())
                .variables(a.getVariables())
                .deadline(a.getDeadline())
                .retryCount(a.getRetryCount())
                .correlationId(correlationId)
                .converter(variableConverter)
                .build();
    }

    // -----------------------------------------------------------------
    // Sleep helpers
    // -----------------------------------------------------------------

    private void sleepUninterruptibly(Duration duration) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            return;
        }
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            running.set(false);
        }
    }

    private void sleepUntilOr(long epochMillisTarget, Duration fallbackFloor) {
        long now = System.currentTimeMillis();
        long wait = Math.max(fallbackFloor.toMillis(), epochMillisTarget - now);
        sleepUninterruptibly(Duration.ofMillis(wait));
    }
}