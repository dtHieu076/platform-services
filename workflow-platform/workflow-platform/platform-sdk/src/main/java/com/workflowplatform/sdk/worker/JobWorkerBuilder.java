package com.workflowplatform.sdk.worker;

import com.workflowplatform.sdk.api.JobHandler;
import com.workflowplatform.sdk.api.JobSource;
import com.workflowplatform.sdk.api.VariableConverter;
import com.workflowplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.workflowplatform.sdk.client.job.JobOperations;
import com.workflowplatform.sdk.client.worker.WorkerOperations;
import com.workflowplatform.sdk.dto.worker.RegisterWorkerRequest;
import com.workflowplatform.sdk.dto.worker.RegisterWorkerResponse;
import com.workflowplatform.sdk.worker.argument.ArgumentResolverRegistry;
import com.workflowplatform.sdk.worker.argument.HandlerMethodInvoker;
import com.workflowplatform.sdk.worker.config.JobSourceMode;
import com.workflowplatform.sdk.worker.config.ShutdownConfig;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.impl.DefaultJobWorker;
import com.workflowplatform.sdk.worker.lifecycle.GracefulShutdown;
import com.workflowplatform.sdk.worker.lifecycle.HeartbeatLoop;
import com.workflowplatform.sdk.worker.lifecycle.HttpLongPollJobSource;
import com.workflowplatform.sdk.worker.lifecycle.JobDispatcher;
import com.workflowplatform.sdk.worker.lifecycle.ThreadPoolManager;
import com.workflowplatform.sdk.worker.resilience.BackoffPolicy;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;
import com.workflowplatform.sdk.worker.resilience.ReconnectStrategy;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fluent builder that constructs, wires and starts a {@link JobWorker} (US-053). */
public final class JobWorkerBuilder {

  private static final Logger LOG = LoggerFactory.getLogger(JobWorkerBuilder.class);

  private final JobOperations jobOps;
  private final HeartbeatOperations heartbeatOps;
  private final WorkerOperations workerOps;
  private final VariableConverter variableConverter;
  private final ArgumentResolverRegistry resolverRegistry;
  private final JobSourceMode mode;

  private final List<String> topics = new ArrayList<>();
  private String workerId;
  private String serviceName;
  private String podName;
  private String version;
  private String zone;
  private int maxJobsActive = 10;
  private long jobTimeoutMs = 300_000L;
  private Duration longPollTimeout = Duration.ofSeconds(30);
  private Duration pollInterval = Duration.ofSeconds(1);

  private JobHandler handler;

  private ShutdownConfig shutdownConfig;
  private BackoffPolicy backoffPolicy;
  private CircuitBreaker.Builder circuitBuilder;

  public JobWorkerBuilder(
      JobOperations jobOps,
      HeartbeatOperations heartbeatOps,
      WorkerOperations workerOps,
      VariableConverter variableConverter,
      JobSourceMode mode) {
    this.jobOps = Objects.requireNonNull(jobOps, "jobOps must not be null");
    this.heartbeatOps = Objects.requireNonNull(heartbeatOps, "heartbeatOps must not be null");
    this.workerOps = Objects.requireNonNull(workerOps, "workerOps must not be null");
    this.variableConverter =
        Objects.requireNonNull(variableConverter, "variableConverter must not be null");
    this.mode = Objects.requireNonNull(mode, "mode must not be null");
    this.resolverRegistry = ArgumentResolverRegistry.defaultRegistry(variableConverter);
  }

  public JobWorkerBuilder topic(String topic) {
    Objects.requireNonNull(topic, "topic must not be null");
    this.topics.add(topic);
    return this;
  }

  public JobWorkerBuilder topics(List<String> topics) {
    this.topics.clear();
    this.topics.addAll(Objects.requireNonNull(topics, "topics must not be null"));
    return this;
  }

  public JobWorkerBuilder workerId(String workerId) {
    this.workerId = workerId;
    return this;
  }

  public JobWorkerBuilder serviceName(String serviceName) {
    this.serviceName = serviceName;
    return this;
  }

  public JobWorkerBuilder podName(String podName) {
    this.podName = podName;
    return this;
  }

  public JobWorkerBuilder version(String version) {
    this.version = version;
    return this;
  }

  public JobWorkerBuilder zone(String zone) {
    this.zone = zone;
    return this;
  }

  public JobWorkerBuilder maxJobsActive(int maxJobsActive) {
    this.maxJobsActive = maxJobsActive;
    return this;
  }

  public JobWorkerBuilder jobTimeoutMs(long jobTimeoutMs) {
    this.jobTimeoutMs = jobTimeoutMs;
    return this;
  }

  public JobWorkerBuilder longPollTimeout(Duration longPollTimeout) {
    this.longPollTimeout = longPollTimeout;
    return this;
  }

  public JobWorkerBuilder pollInterval(Duration pollInterval) {
    this.pollInterval = pollInterval;
    return this;
  }

  public JobWorkerBuilder handler(JobHandler handler) {
    this.handler = Objects.requireNonNull(handler, "handler must not be null");
    return this;
  }

  public JobWorkerBuilder handlerMethod(Object bean, Method method) {
    this.handler = new HandlerMethodInvoker(bean, method, resolverRegistry);
    return this;
  }

  public JobWorkerBuilder shutdownConfig(ShutdownConfig shutdownConfig) {
    this.shutdownConfig = shutdownConfig;
    return this;
  }

  public JobWorkerBuilder backoffPolicy(BackoffPolicy backoffPolicy) {
    this.backoffPolicy = backoffPolicy;
    return this;
  }

  public JobWorkerBuilder circuitBreaker(CircuitBreaker.Builder circuitBuilder) {
    this.circuitBuilder = circuitBuilder;
    return this;
  }

  public JobWorker open() {
    validate();

    // ----- Step 2: resolve identity (một lần duy nhất) -----
    String resolvedPodName = podName != null ? podName : detectHostname();
    String resolvedServiceName = serviceName != null ? serviceName : "sdk";
    String effectiveWorkerId =
        workerId != null && !workerId.isBlank()
            ? workerId
            : generateWorkerId(resolvedServiceName, resolvedPodName);

    // ----- Step 3: build "requested config" (dùng cho metadata + register) -----
    WorkerConfig requestedConfig =
        WorkerConfig.builder()
            .workerId(effectiveWorkerId)
            .serviceName(serviceName)
            .podName(resolvedPodName)
            .version(version)
            .zone(zone)
            .topics(List.copyOf(topics))
            .maxJobsActive(maxJobsActive)
            .jobTimeoutMs(jobTimeoutMs)
            .longPollTimeout(longPollTimeout)
            .pollInterval(pollInterval)
            .build();

    // ----- Step 4-5: register worker, nhận granted topics -----
    RegisterWorkerResponse registration = registerWorker(requestedConfig);

    // ----- Step 6: validate granted topics non-empty (fail-fast) -----
    List<String> grantedTopics =
        registration.getGrantedTopics() == null
            ? List.of()
            : List.copyOf(registration.getGrantedTopics());
    if (grantedTopics.isEmpty()) {
      throw new IllegalStateException(
          "WORKER_NO_GRANTED_TOPICS: Platform granted no topics to worker '"
              + effectiveWorkerId
              + "'. Requested="
              + topics
              + "; rejected="
              + describeRejections(registration.getRejectedTopics()));
    }

    // ----- Step 7: log rejected topics (partial grant) -----
    logRejectedTopics(effectiveWorkerId, registration.getRejectedTopics());

    // ----- Step 8: build "final config" với granted topics -----
    WorkerConfig config =
        WorkerConfig.builder()
            .workerId(effectiveWorkerId)
            .serviceName(serviceName)
            .podName(resolvedPodName)
            .version(version)
            .zone(zone)
            .topics(grantedTopics)
            .maxJobsActive(maxJobsActive)
            .jobTimeoutMs(jobTimeoutMs)
            .longPollTimeout(longPollTimeout)
            .pollInterval(pollInterval)
            .build();

    // ----- Step 9: build shutdown / backoff / circuit -----
    ShutdownConfig effectiveShutdownConfig =
        shutdownConfig != null ? shutdownConfig : ShutdownConfig.defaultConfig();

    BackoffPolicy effectiveBackoff =
        backoffPolicy != null ? backoffPolicy : BackoffPolicy.defaultPolicy();

    CircuitBreaker circuit =
        (circuitBuilder != null ? circuitBuilder : CircuitBreaker.builder())
            .workerId(effectiveWorkerId)
            .build();

    // ----- Step 10: create runtime components -----
    ThreadPoolManager pool = new ThreadPoolManager(effectiveWorkerId, maxJobsActive);
    ReconnectStrategy reconnect = new ReconnectStrategy(effectiveBackoff, effectiveWorkerId);
    JobDispatcher dispatcher = new JobDispatcher(effectiveWorkerId, handler, jobOps, pool);
    HeartbeatLoop heartbeatLoop = new HeartbeatLoop(config, heartbeatOps, dispatcher, circuit);

    JobSource jobSource = createJobSource(config, pool, reconnect, circuit);

    GracefulShutdown shutdown =
        new GracefulShutdown(
            config, effectiveShutdownConfig, jobSource, heartbeatLoop, dispatcher, pool, jobOps);

    // ----- Step 11: start worker -----
    DefaultJobWorker worker =
        new DefaultJobWorker(config, jobSource, dispatcher, heartbeatLoop, pool, shutdown);
    worker.start();
    return worker;
  }

  /**
   * Build request + gọi Platform đăng ký worker.
   *
   * <p>Hành vi đồng bộ (SD-DEC-4 Option A): {@code open()} chặn cho đến khi register hoàn tất. Nếu
   * register fail, exception bubble lên caller — Spring {@code JobWorkerLifecycle} sẽ fail-fast
   * context theo.
   */
  private RegisterWorkerResponse registerWorker(WorkerConfig requestedConfig) {
    RegisterWorkerRequest request =
        RegisterWorkerRequest.builder()
            .workerId(requestedConfig.getWorkerId())
            .topicNames(requestedConfig.getTopics())
            .maxJobs(requestedConfig.getMaxJobsActive())
            .jobTimeoutMs(requestedConfig.getJobTimeoutMs())
            .metadata(requestedConfig.toMetadata())
            .build();

    LOG.info(
        "worker={} — registering with Platform (topics={}, maxJobs={}, jobTimeoutMs={})",
        requestedConfig.getWorkerId(),
        requestedConfig.getTopics(),
        requestedConfig.getMaxJobsActive(),
        requestedConfig.getJobTimeoutMs());

    RegisterWorkerResponse response = workerOps.register(request);

    LOG.info(
        "worker={} — registered OK (granted={}, rejected={})",
        response.getWorkerId(),
        response.getGrantedTopics(),
        describeRejections(response.getRejectedTopics()));

    return response;
  }

  /**
   * Log từng topic bị Platform từ chối ở mức WARN (SD-DEC-2 Option A). Không throw — partial grant
   * vẫn hợp lệ (UC-SDK-01 A10 bước 6).
   */
  private void logRejectedTopics(
      String effectiveWorkerId, List<RegisterWorkerResponse.RejectedTopic> rejected) {
    if (rejected == null || rejected.isEmpty()) {
      return;
    }
    for (RegisterWorkerResponse.RejectedTopic rt : rejected) {
      LOG.warn(
          "worker={} — topic '{}' rejected by Platform: {}",
          effectiveWorkerId,
          rt.getTopicName(),
          rt.getReason());
    }
  }

  /**
   * Format danh sách rejected topics cho log + exception message. Dùng khi diagnostic fail-fast.
   */
  private static String describeRejections(List<RegisterWorkerResponse.RejectedTopic> rejected) {
    if (rejected == null || rejected.isEmpty()) {
      return "[]";
    }
    return rejected.stream()
        .map(rt -> rt.getTopicName() + "(" + rt.getReason() + ")")
        .toList()
        .toString();
  }

  private void validate() {
    if (topics.isEmpty()) {
      throw new IllegalStateException(
          "At least one topic must be set via topic(...) or topics(...)");
    }
    if (handler == null) {
      throw new IllegalStateException(
          "A handler must be set via handler(...) or handlerMethod(...)");
    }
  }

  private static String detectHostname() {
    try {
      return InetAddress.getLocalHost().getHostName();
    } catch (UnknownHostException ex) {
      return "unknown-host";
    }
  }

  private static String generateWorkerId(String serviceName, String podName) {
    String shortHost = podName != null ? podName.split("\\.")[0] : "unknown";
    String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    return serviceName + "-" + shortHost + "-" + suffix;
  }

  private JobSource createJobSource(
      WorkerConfig config,
      ThreadPoolManager pool,
      ReconnectStrategy reconnect,
      CircuitBreaker circuit) {
    return new HttpLongPollJobSource(config, jobOps, pool, reconnect, circuit, variableConverter);
  }
}
