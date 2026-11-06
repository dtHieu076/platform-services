package com.workflowplatform.sdk.worker;

import com.workflowplatform.sdk.api.handler.JobHandler;
import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.api.transport.VariableConverter;
import com.workflowplatform.sdk.client.WorkflowPlatformConfig;
import com.workflowplatform.sdk.worker.argument.ArgumentResolverRegistry;
import com.workflowplatform.sdk.worker.argument.HandlerMethodInvoker;
import com.workflowplatform.sdk.worker.config.JobContextConfig;
import com.workflowplatform.sdk.worker.config.ShutdownConfig;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.context.JobLogBuffer;
import com.workflowplatform.sdk.worker.context.redaction.LogRedactor;
import com.workflowplatform.sdk.worker.impl.DefaultJobWorker;
import com.workflowplatform.sdk.worker.lifecycle.ContextPullHandler;
import com.workflowplatform.sdk.worker.lifecycle.GracefulShutdown;
import com.workflowplatform.sdk.worker.lifecycle.HeartbeatLoop;
import com.workflowplatform.sdk.worker.lifecycle.JobDispatcher;
import com.workflowplatform.sdk.worker.lifecycle.SessionStateTracker;
import com.workflowplatform.sdk.worker.lifecycle.ThreadPoolManager;
import com.workflowplatform.sdk.worker.resilience.BackoffPolicy;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;
import com.workflowplatform.sdk.worker.resilience.ReconnectStrategy;
import com.workflowplatform.sdk.worker.stream.WebSocketJobStream;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Fluent builder that constructs, wires and starts a WebSocket {@link JobWorker}. */
public final class JobWorkerBuilder {
  private static final Set<String> SDK_FEATURES =
      Set.of("contextPull", "jobLogBuffer", "sessionTelemetry", "structuredFail");

  private final WorkflowPlatformConfig platformConfig;
  private final VariableConverter variableConverter;
  private final ArgumentResolverRegistry resolverRegistry;
  private JobContextConfig contextConfig;
  private JobLogBuffer jobLogBuffer;
  private LogRedactor logRedactor;

  private final List<String> topics = new ArrayList<>();
  private String workerId;
  private String serviceName;
  private String podName;
  private String version;
  private String zone;
  private int maxJobsActive = 10;
  private long jobTimeoutMs = 300_000L;

  private JobHandler handler;
  private ShutdownConfig shutdownConfig;
  private BackoffPolicy backoffPolicy;
  private CircuitBreaker.Builder circuitBuilder;

  public JobWorkerBuilder(
      WorkflowPlatformConfig platformConfig, VariableConverter variableConverter) {
    this.platformConfig = Objects.requireNonNull(platformConfig, "platformConfig");
    this.variableConverter = Objects.requireNonNull(variableConverter, "variableConverter");
    this.resolverRegistry = ArgumentResolverRegistry.defaultRegistry(variableConverter);
  }

  // ---------- fluent setters (giữ nguyên như bản cũ) ----------

  public JobWorkerBuilder jobContextConfig(JobContextConfig v) {
    this.contextConfig = v;
    return this;
  }

  public JobWorkerBuilder logRedactor(LogRedactor v) {
    this.logRedactor = v;
    return this;
  }

  public JobWorkerBuilder jobLogBuffer(JobLogBuffer v) {
    this.jobLogBuffer = v;
    return this;
  }

  public JobWorkerBuilder topic(String topic) {
    this.topics.add(Objects.requireNonNull(topic));
    return this;
  }

  public JobWorkerBuilder topics(List<String> topics) {
    this.topics.clear();
    this.topics.addAll(Objects.requireNonNull(topics));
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

  public JobWorkerBuilder handler(JobHandler handler) {
    this.handler = Objects.requireNonNull(handler);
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

  // ---------- open ----------

  public JobWorker open() {
    validate();

    String resolvedPodName = podName != null ? podName : detectHostname();
    String resolvedServiceName = serviceName != null ? serviceName : "sdk";

    String effectiveWorkerId =
        (workerId != null && !workerId.isBlank())
            ? workerId
            : generateWorkerId(resolvedServiceName, resolvedPodName);

    if (isGenericWorkerId(effectiveWorkerId)) {
      throw new IllegalStateException(
          "workerId '"
              + effectiveWorkerId
              + "' is too generic and will collide across "
              + "services/instances. Use the auto-generated ID (leave workerId unset) or "
              + "supply one containing service name + hostname + nonce.");
    }

    WorkerConfig workerConfig =
        WorkerConfig.builder()
            .workerId(effectiveWorkerId)
            .serviceName(serviceName)
            .podName(resolvedPodName)
            .version(version)
            .zone(zone)
            .topics(List.copyOf(topics))
            .maxJobsActive(maxJobsActive)
            .jobTimeoutMs(jobTimeoutMs)
            .features(SDK_FEATURES)
            .build();

    ShutdownConfig effectiveShutdown =
        (shutdownConfig != null) ? shutdownConfig : ShutdownConfig.defaultConfig();
    BackoffPolicy effectiveBackoff =
        (backoffPolicy != null) ? backoffPolicy : BackoffPolicy.defaultPolicy();
    CircuitBreaker circuit =
        (circuitBuilder != null ? circuitBuilder : CircuitBreaker.builder())
            .workerId(effectiveWorkerId)
            .build();

    com.workflowplatform.sdk.worker.config.JobContextConfig effectiveCtx =
        contextConfig != null
            ? contextConfig
            : com.workflowplatform.sdk.worker.config.JobContextConfig.defaults();
    com.workflowplatform.sdk.worker.context.JobLogBuffer effectiveBuffer =
        jobLogBuffer != null
            ? jobLogBuffer
            : new com.workflowplatform.sdk.worker.context.InMemoryJobLogBuffer(effectiveCtx);
    com.workflowplatform.sdk.worker.context.redaction.LogRedactor effectiveRedactor =
        logRedactor != null ? logRedactor : effectiveCtx.redactor();

    ThreadPoolManager pool = new ThreadPoolManager(effectiveWorkerId, maxJobsActive);
    ReconnectStrategy reconnect = new ReconnectStrategy(effectiveBackoff, effectiveWorkerId);
    SessionStateTracker sessionTracker = new SessionStateTracker();

    ContextPullHandler contextPullHandler =
        new ContextPullHandler(effectiveBuffer, effectiveRedactor, effectiveWorkerId);

    JobStream stream =
        new WebSocketJobStream(
            workerConfig,
            platformConfig.deriveWsUrl(),
            requireApiKey(),
            platformConfig.getEnvironment(),
            reconnect,
            circuit,
            variableConverter,
            contextPullHandler,
            sessionTracker);

    JobDispatcher dispatcher =
        new JobDispatcher(
            effectiveWorkerId,
            handler,
            stream,
            pool,
            effectiveBuffer,
            effectiveRedactor,
            effectiveCtx);
    HeartbeatLoop heartbeatLoop =
        new HeartbeatLoop(
            workerConfig,
            stream,
            dispatcher,
            circuit,
            platformConfig.getWsHeartbeatInterval(),
            sessionTracker);

    GracefulShutdown shutdown =
        new GracefulShutdown(
            workerConfig, effectiveShutdown, stream, heartbeatLoop, dispatcher, pool);

    DefaultJobWorker worker =
        new DefaultJobWorker(workerConfig, stream, dispatcher, heartbeatLoop, pool, shutdown);
    worker.start();
    return worker;
  }

  private static boolean isGenericWorkerId(String id) {
    String normalized = id.trim().toLowerCase();
    return normalized.equals("default")
        || normalized.equals("worker")
        || normalized.equals("sdk")
        || normalized.length() < 8;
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

  private String requireApiKey() {
    String key = platformConfig.getApiKey();
    if (key == null || key.isBlank()) {
      throw new IllegalStateException("API key is required for WebSocket worker mode");
    }
    return key;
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
}
