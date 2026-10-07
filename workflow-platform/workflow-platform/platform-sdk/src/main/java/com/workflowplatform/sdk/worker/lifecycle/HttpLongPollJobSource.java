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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

  public HttpLongPollJobSource(
      WorkerConfig config,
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
      LOG.debug(
          "job_source_start_skipped workerId={} reason=already_running", config.getWorkerId());
      return;
    }

    loopThread = new Thread(this, "sdk-fetch-" + config.getWorkerId());
    loopThread.setDaemon(false);
    loopThread.start();

    LOG.info(
        "job_source_started workerId={} topics={} maxJobsActive={}"
            + " jobTimeoutMs={} longPollTimeoutMs={} pollIntervalMs={}",
        config.getWorkerId(),
        config.getTopics(),
        config.getMaxJobsActive(),
        config.getJobTimeoutMs(),
        config.getLongPollTimeout().toMillis(),
        config.getPollInterval().toMillis());
  }

  @Override
  public void stop() {
    boolean wasRunning = running.getAndSet(false);

    LOG.info(
        "job_source_stop_requested workerId={} wasRunning={} threadName={}",
        config.getWorkerId(),
        wasRunning,
        loopThread == null ? null : loopThread.getName());
  }

  @Override
  public boolean awaitStop(Duration timeout) throws InterruptedException {
    Thread thread = loopThread;

    if (thread == null) {
      return true;
    }

    long startedAtNanos = System.nanoTime();
    thread.join(timeout.toMillis());

    boolean stopped = !thread.isAlive();
    long elapsedMs = elapsedMillis(startedAtNanos);

    LOG.info(
        "job_source_await_stop_finished workerId={} stopped={}" + " timeoutMs={} elapsedMs={}",
        config.getWorkerId(),
        stopped,
        timeout.toMillis(),
        elapsedMs);

    return stopped;
  }

  @Override
  public boolean isRunning() {
    return running.get();
  }

  // -----------------------------------------------------------------
  // Fetch loop
  // -----------------------------------------------------------------

  @Override
  public void run() {
    LOG.info(
        "job_source_loop_entered workerId={} threadName={}",
        config.getWorkerId(),
        Thread.currentThread().getName());

    while (running.get()) {
      try {
        oneIteration();
      } catch (PlatformAuthException authException) {
        LOG.error(
            "job_fetch_authentication_failed workerId={}"
                + " action=stop_fetch_loop errorType={} errorMessage={}",
            config.getWorkerId(),
            authException.getClass().getSimpleName(),
            authException.getMessage(),
            authException);

        running.set(false);
      } catch (Throwable throwable) {
        LOG.error(
            "job_fetch_iteration_unexpected_failure workerId={}"
                + " errorType={} errorMessage={} nextDelayMs={}",
            config.getWorkerId(),
            throwable.getClass().getSimpleName(),
            throwable.getMessage(),
            safeDurationMillis(config.getPollInterval()),
            throwable);

        sleepUninterruptibly(config.getPollInterval());
      }
    }

    LOG.info(
        "job_source_loop_exited workerId={} threadName={} interrupted={}",
        config.getWorkerId(),
        Thread.currentThread().getName(),
        Thread.currentThread().isInterrupted());
  }

  private void oneIteration() throws PlatformAuthException {
    int capacity = pool.availableCapacity();

    if (capacity == 0) {
      LOG.debug(
          "job_fetch_skipped workerId={} reason=thread_pool_saturated"
              + " activeJobs={} maxJobsActive={} nextDelayMs={}",
          config.getWorkerId(),
          pool.getActiveJobs(),
          pool.getMaxJobsActive(),
          safeDurationMillis(config.getPollInterval()));

      sleepUninterruptibly(config.getPollInterval());
      return;
    }

    try {
      circuit.beforeAttempt();
    } catch (CircuitOpenException exception) {
      LOG.debug(
          "job_fetch_skipped workerId={} reason=circuit_open"
              + " retryAfter={} nextDelayFloorMs={}",
          config.getWorkerId(),
          exception.getRetryAfter(),
          safeDurationMillis(config.getPollInterval()));

      sleepUntilOr(exception.getRetryAfter().toEpochMilli(), config.getPollInterval());

      return;
    }

    FetchJobsResponse response;
    long fetchStartedAtNanos = System.nanoTime();

    try {
      response = fetch(capacity);

      LOG.debug(
          "job_fetch_request_succeeded workerId={} capacity={}" + " elapsedMs={}",
          config.getWorkerId(),
          capacity,
          elapsedMillis(fetchStartedAtNanos));
    } catch (PlatformAuthException authException) {
      LOG.error(
          "job_fetch_request_failed workerId={} capacity={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          config.getWorkerId(),
          capacity,
          elapsedMillis(fetchStartedAtNanos),
          authException.getClass().getSimpleName(),
          authException.getMessage(),
          authException);

      throw authException;
    } catch (PlatformException platformException) {
      reconnect.recordFailure();
      circuit.recordFailure();

      Duration backoff = reconnect.nextBackoff();

      LOG.warn(
          "job_fetch_request_failed workerId={} capacity={}"
              + " elapsedMs={} httpStatus={} errorCode={}"
              + " errorType={} errorMessage={} nextBackoffMs={}",
          config.getWorkerId(),
          capacity,
          elapsedMillis(fetchStartedAtNanos),
          platformException.getHttpStatus(),
          platformException.getErrorCode(),
          platformException.getClass().getSimpleName(),
          platformException.getMessage(),
          safeDurationMillis(backoff),
          platformException);

      sleepUninterruptibly(backoff);
      return;
    }

    reconnect.recordSuccess();
    circuit.recordSuccess();

    List<ActivatedJob> jobs = response == null ? null : response.getJobs();

    if (jobs == null || jobs.isEmpty()) {
      LOG.debug(
          "job_fetch_empty workerId={} capacity={}" + " nextPollDelayMs={}",
          config.getWorkerId(),
          capacity,
          safeDurationMillis(config.getPollInterval()));

      sleepUninterruptibly(config.getPollInterval());
      return;
    }

    LOG.info(
        "job_fetch_received workerId={} fetchedCount={}"
            + " availableCapacity={} activePoolJobs={}",
        config.getWorkerId(),
        jobs.size(),
        capacity,
        pool.getActiveJobs());

    for (ActivatedJob activated : jobs) {
      logActivatedJob(activated);

      Job job = toJob(activated);

      LOG.debug(
          "job_dispatch_callback_invoking workerId={} jobKey={}"
              + " topic={} processInstanceId={} elementId={}",
          config.getWorkerId(),
          job.getJobKey().asLong(),
          job.getTopicName(),
          job.getProcessInstanceId(),
          job.getElementId());

      onJobReceived.accept(job);
    }
  }

  private FetchJobsResponse fetch(int capacity) {
    int askFor = Math.min(capacity, config.getMaxJobsActive());

    FetchJobsRequest request =
        FetchJobsRequest.builder()
            .workerId(config.getWorkerId())
            .topicNames(config.getTopics())
            .maxJobs(askFor)
            .jobTimeoutMs((int) config.getJobTimeoutMs())
            .longPollMs((int) config.getLongPollTimeout().toMillis())
            .build();

    LOG.debug(
        "job_fetch_request_started workerId={} topics={}"
            + " requestedMaxJobs={} availableCapacity={}"
            + " jobTimeoutMs={} longPollMs={}",
        config.getWorkerId(),
        config.getTopics(),
        askFor,
        capacity,
        config.getJobTimeoutMs(),
        config.getLongPollTimeout().toMillis());

    return jobOps.fetch(request);
  }

  private void logActivatedJob(ActivatedJob activated) {
    if (activated == null) {
      LOG.warn("job_activated_invalid workerId={} reason=null_job", config.getWorkerId());
      return;
    }

    Instant now = Instant.now();
    Instant deadline = activated.getDeadline();

    LOG.info(
        "job_activated workerId={} jobKey={} topic={}"
            + " processInstanceId={} processKey={}"
            + " elementId={} elementInstanceKey={}"
            + " deadline={} remainingLockMs={} retryCount={}"
            + " variableCount={} variableNames={}",
        config.getWorkerId(),
        activated.getJobKey(),
        activated.getTopicName(),
        activated.getProcessInstanceId(),
        activated.getProcessKey(),
        activated.getElementId(),
        activated.getElementInstanceKey(),
        deadline,
        remainingLockMillis(deadline, now),
        activated.getRetryCount(),
        variableCount(activated.getVariables()),
        variableNames(activated.getVariables()));
  }

  private Job toJob(ActivatedJob activated) {
    String correlationId = null;

    if (activated.getVariables() != null) {
      Object value = activated.getVariables().get("correlationId");
      correlationId = value == null ? null : value.toString();
    }

    return Job.builder()
        .jobKey(JobKey.of(activated.getJobKey()))
        .topicName(activated.getTopicName())
        .processInstanceId(activated.getProcessInstanceId())
        .processKey(activated.getProcessKey())
        .elementId(activated.getElementId())
        .elementName(activated.getElementName())
        .elementInstanceKey(activated.getElementInstanceKey())
        .variables(activated.getVariables())
        .deadline(activated.getDeadline())
        .retryCount(activated.getRetryCount())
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
    } catch (InterruptedException interruptedException) {
      Thread.currentThread().interrupt();
      running.set(false);

      LOG.debug(
          "job_source_sleep_interrupted workerId={} requestedSleepMs={}",
          config.getWorkerId(),
          duration.toMillis());
    }
  }

  private void sleepUntilOr(long epochMillisTarget, Duration fallbackFloor) {
    long now = System.currentTimeMillis();
    long wait = Math.max(fallbackFloor.toMillis(), epochMillisTarget - now);

    sleepUninterruptibly(Duration.ofMillis(wait));
  }

  // -----------------------------------------------------------------
  // Diagnostic helpers
  // -----------------------------------------------------------------

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }

  private static long remainingLockMillis(Instant deadline, Instant now) {
    if (deadline == null) {
      return -1L;
    }

    return deadline.toEpochMilli() - now.toEpochMilli();
  }

  private static int variableCount(Map<String, Object> variables) {
    return variables == null ? 0 : variables.size();
  }

  private static Set<String> variableNames(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return Set.of();
    }

    return new TreeSet<>(variables.keySet());
  }

  private static long safeDurationMillis(Duration duration) {
    return duration == null ? -1L : duration.toMillis();
  }
}
