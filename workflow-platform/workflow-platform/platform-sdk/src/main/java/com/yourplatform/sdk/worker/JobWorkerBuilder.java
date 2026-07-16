package com.yourplatform.sdk.worker;

import com.yourplatform.sdk.api.JobHandler;
import com.yourplatform.sdk.api.VariableConverter;
import com.yourplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.yourplatform.sdk.client.job.JobOperations;
import com.yourplatform.sdk.worker.argument.ArgumentResolverRegistry;
import com.yourplatform.sdk.worker.argument.HandlerMethodInvoker;
import com.yourplatform.sdk.worker.config.ShutdownConfig;
import com.yourplatform.sdk.worker.config.WorkerConfig;
import com.yourplatform.sdk.worker.impl.DefaultJobWorker;
import com.yourplatform.sdk.worker.lifecycle.GracefulShutdown;
import com.yourplatform.sdk.worker.lifecycle.HeartbeatLoop;
import com.yourplatform.sdk.worker.lifecycle.JobDispatcher;
import com.yourplatform.sdk.worker.lifecycle.ThreadPoolManager;
import com.yourplatform.sdk.worker.resilience.BackoffPolicy;
import com.yourplatform.sdk.worker.resilience.CircuitBreaker;
import com.yourplatform.sdk.worker.resilience.ReconnectStrategy;

import com.yourplatform.sdk.api.JobSource;
import com.yourplatform.sdk.worker.config.JobSourceMode;
import com.yourplatform.sdk.worker.lifecycle.HttpLongPollJobSource;

import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Fluent builder that constructs, wires and starts a {@link JobWorker}
 * (US-053).
 *
 * <p>
 * This is the Tier-2 entry point of the SDK — the imperative
 * counterpart of the Tier-3 {@code @JobWorker} annotation processed by
 * {@code platform-sdk-spring} in Vòng 7. Both tiers end up producing
 * the same {@link DefaultJobWorker} internally.
 *
 * <p>
 * Typical usage:
 * 
 * <pre>
 * JobWorker worker = client.newJobWorker()
 *         .topic("payment-process")
 *         .maxJobsActive(20)
 *         .jobTimeoutMs(600_000)
 *         .handler((Job job) -&gt; JobResult.complete())
 *         .open();
 * </pre>
 *
 * <p>
 * <b>Observability metadata (Vòng 8 Lượt 1).</b> The builder also
 * accepts identity hints — {@link #serviceName(String)},
 * {@link #podName(String)}, {@link #version(String)},
 * {@link #zone(String)} — that flow into the {@code metadata} block on
 * the register request so operators can identify the running instance
 * via {@code GET /api/v1/workers}. When left unset, the SDK auto-detects
 * sensible defaults ({@code hostname} for {@code podName}, generated
 * UUID suffix for {@code workerId}).
 *
 * <p>
 * Not thread-safe; use a fresh builder per worker.
 */
public final class JobWorkerBuilder {

    // -----------------------------------------------------------------
    // Collaborators — injected once at builder creation
    // -----------------------------------------------------------------

    private final JobOperations jobOps;
    private final HeartbeatOperations heartbeatOps;
    private final VariableConverter variableConverter;
    private final ArgumentResolverRegistry resolverRegistry;
    private final JobSourceMode mode;

    // -----------------------------------------------------------------
    // Fluent-configurable fields
    // -----------------------------------------------------------------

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

    // -----------------------------------------------------------------
    // Construction — called by WorkflowPlatformClient
    // -----------------------------------------------------------------

    public JobWorkerBuilder(JobOperations jobOps,
            HeartbeatOperations heartbeatOps,
            VariableConverter variableConverter,
            JobSourceMode mode) {
        this.jobOps = Objects.requireNonNull(jobOps, "jobOps must not be null");
        this.heartbeatOps = Objects.requireNonNull(heartbeatOps, "heartbeatOps must not be null");
        this.variableConverter = Objects.requireNonNull(variableConverter, "variableConverter must not be null");
        this.mode = Objects.requireNonNull(mode, "mode must not be null");
        this.resolverRegistry = ArgumentResolverRegistry.defaultRegistry(variableConverter);
    }

    // -----------------------------------------------------------------
    // Fluent setters — topics
    // -----------------------------------------------------------------

    /** Adds a topic to fetch jobs for. May be called multiple times. */
    public JobWorkerBuilder topic(String topic) {
        Objects.requireNonNull(topic, "topic must not be null");
        this.topics.add(topic);
        return this;
    }

    /** Replaces the current topic list with the given list. */
    public JobWorkerBuilder topics(List<String> topics) {
        this.topics.clear();
        this.topics.addAll(Objects.requireNonNull(topics, "topics must not be null"));
        return this;
    }

    // -----------------------------------------------------------------
    // Fluent setters — identity
    // -----------------------------------------------------------------

    /** Overrides the SDK-generated worker id. Optional. */
    public JobWorkerBuilder workerId(String workerId) {
        this.workerId = workerId;
        return this;
    }

    /**
     * Sets the logical service name (Vòng 8 Lượt 1). Also used as the
     * prefix of the auto-generated {@code workerId} when
     * {@link #workerId(String)} is not called explicitly.
     */
    public JobWorkerBuilder serviceName(String serviceName) {
        this.serviceName = serviceName;
        return this;
    }

    /**
     * Sets the pod name / hostname (Vòng 8 Lượt 1). When left unset the
     * SDK auto-detects the local hostname via
     * {@link InetAddress#getLocalHost()}.
     */
    public JobWorkerBuilder podName(String podName) {
        this.podName = podName;
        return this;
    }

    /** Sets the service version tag (Vòng 8 Lượt 1). Optional. */
    public JobWorkerBuilder version(String version) {
        this.version = version;
        return this;
    }

    /** Sets the deployment zone / region (Vòng 8 Lượt 1). Optional. */
    public JobWorkerBuilder zone(String zone) {
        this.zone = zone;
        return this;
    }

    // -----------------------------------------------------------------
    // Fluent setters — sizing
    // -----------------------------------------------------------------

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

    // -----------------------------------------------------------------
    // Fluent setters — handler
    // -----------------------------------------------------------------

    /** Sets the handler as a lambda (Tier-2 imperative usage). */
    public JobWorkerBuilder handler(JobHandler handler) {
        this.handler = Objects.requireNonNull(handler, "handler must not be null");
        return this;
    }

    /**
     * Sets the handler as a reflection method (Tier-3 annotation usage).
     * The method must return {@code JobResult}; parameters are resolved
     * by the default argument-resolver chain.
     */
    public JobWorkerBuilder handlerMethod(Object bean, Method method) {
        this.handler = new HandlerMethodInvoker(bean, method, resolverRegistry);
        return this;
    }

    // -----------------------------------------------------------------
    // Fluent setters — advanced
    // -----------------------------------------------------------------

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

    // -----------------------------------------------------------------
    // Terminal — build + start
    // -----------------------------------------------------------------

    /**
     * Builds the worker, wires its collaborators, and starts the fetch
     * and heartbeat loops. Returns immediately after starting; the loops
     * run on their own threads.
     *
     * @throws IllegalStateException if required fields are missing
     */
    public JobWorker open() {
        validate();

        String resolvedPodName = podName != null ? podName : detectHostname();
        String resolvedServiceName = serviceName != null ? serviceName : "sdk";
        String effectiveWorkerId = workerId != null && !workerId.isBlank()
                ? workerId
                : generateWorkerId(resolvedServiceName, resolvedPodName);

        WorkerConfig config = WorkerConfig.builder()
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

        ShutdownConfig effectiveShutdownConfig = shutdownConfig != null
                ? shutdownConfig
                : ShutdownConfig.defaultConfig();

        BackoffPolicy effectiveBackoff = backoffPolicy != null
                ? backoffPolicy
                : BackoffPolicy.defaultPolicy();

        CircuitBreaker circuit = (circuitBuilder != null
                ? circuitBuilder
                : CircuitBreaker.builder())
                .workerId(effectiveWorkerId)
                .build();

        // Wire up the collaborator graph.
        ThreadPoolManager pool = new ThreadPoolManager(effectiveWorkerId, maxJobsActive);
        ReconnectStrategy reconnect = new ReconnectStrategy(effectiveBackoff, effectiveWorkerId);
        JobDispatcher dispatcher = new JobDispatcher(effectiveWorkerId, handler, jobOps, pool);
        HeartbeatLoop heartbeatLoop = new HeartbeatLoop(config, heartbeatOps, dispatcher, circuit);

        // Vòng 8 Lượt 2: Choose JobSource based on mode.
        JobSource jobSource = createJobSource(config, pool, reconnect, circuit);

        GracefulShutdown shutdown = new GracefulShutdown(
                config, effectiveShutdownConfig, jobSource, heartbeatLoop, dispatcher, pool, jobOps);

        DefaultJobWorker worker = new DefaultJobWorker(
                config, jobSource, dispatcher, heartbeatLoop, pool, shutdown);
        worker.start();
        return worker;
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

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

    /**
     * Detects the local hostname. Falls back to {@code "unknown-host"}
     * when DNS resolution fails (rare — typically only in restricted
     * container environments).
     */
    private static String detectHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown-host";
        }
    }

    /**
     * Builds the auto-generated workerId in the
     * {@code {serviceName}-{shortHostname}-{uuid8}} format (Vòng 8 Lượt 1,
     * Option A). The hostname is truncated at any dot boundary so a
     * FQDN like {@code payment-service-7fd8c.example.com} becomes
     * {@code payment-service-7fd8c}.
     */
    private static String generateWorkerId(String serviceName, String podName) {
        String shortHost = podName != null ? podName.split("\\.")[0] : "unknown";
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return serviceName + "-" + shortHost + "-" + suffix;
    }

    private JobSource createJobSource(WorkerConfig config,
            ThreadPoolManager pool,
            ReconnectStrategy reconnect,
            CircuitBreaker circuit) {
        switch (mode) {
            case HTTP_LONG_POLL:
                return new HttpLongPollJobSource(config, jobOps, pool, reconnect, circuit, variableConverter);
            case KAFKA:
                throw new UnsupportedOperationException(
                        "JobSourceMode.KAFKA is reserved for V2 — Zeebe Kafka Exporter "
                                + "and backend JobPublisher are not in place yet. "
                                + "Use JobSourceMode.HTTP_LONG_POLL for now.");
            default:
                throw new IllegalStateException("Unknown JobSourceMode: " + mode);
        }
    }
}