package com.yourplatform.sdk.client;

import com.yourplatform.sdk.api.VariableConverter;
import com.yourplatform.sdk.client.heartbeat.HeartbeatOperations;
import com.yourplatform.sdk.client.heartbeat.HeartbeatOperationsFactory;
import com.yourplatform.sdk.client.job.JobOperations;
import com.yourplatform.sdk.client.job.JobOperationsFactory;
import com.yourplatform.sdk.client.message.MessageOperations;
import com.yourplatform.sdk.client.message.MessageOperationsFactory;
import com.yourplatform.sdk.client.process.ProcessInstanceOperations;
import com.yourplatform.sdk.client.process.ProcessInstanceOperationsFactory;
import com.yourplatform.sdk.client.signal.SignalOperations;
import com.yourplatform.sdk.client.signal.SignalOperationsFactory;
import com.yourplatform.sdk.client.worker.WorkerOperations;
import com.yourplatform.sdk.client.worker.WorkerOperationsFactory;
import com.yourplatform.sdk.transport.HttpClient;
import com.yourplatform.sdk.transport.HttpInterceptor;
import com.yourplatform.sdk.transport.serialization.JacksonVariableConverter;
import com.yourplatform.sdk.worker.JobWorkerBuilder;
import com.yourplatform.sdk.worker.config.JobSourceMode;
import java.util.List;
import java.util.Objects;

/**
 * Single public entry point of the Workflow Platform SDK.
 *
 * <p>
 * Build once at application startup from a {@link WorkflowPlatformConfig}
 * and inject the resulting client as a singleton wherever a Platform
 * call is needed:
 *
 * <pre>
 * PlatformConfig config = PlatformConfig.builder()
 *         .url("https://api.example.com")
 *         .apiKey("svc_xxx.rawSecret")
 *         .environment("production")
 *         .build();
 * WorkflowPlatformClient client = new WorkflowPlatformClient(config);
 *
 * // Anywhere in the app:
 * client.processInstance().start(startRequest);
 * client.message().publish(publishRequest);
 * </pre>
 *
 * <p>
 * The client is thread-safe and is intended to be shared across the
 * entire process. Constructing a new client per request would defeat the
 * underlying HTTP connection pool.
 *
 * <p>
 * Each domain ({@code worker}, {@code job}, {@code heartbeat},
 * {@code processInstance}, {@code message}, {@code signal}) is exposed
 * through its own dedicated operations interface, keeping the top-level
 * API surface flat and predictable.
 *
 * <p>
 * <b>Interceptor chain (Vòng 8):</b> add-on modules such as
 * {@code platform-sdk-spring.tracing.TracingHttpInterceptor} plug into
 * every outbound HTTP request via the {@link HttpInterceptor} chain
 * accepted by the second constructor. The zero-arg overload keeps
 * plain-Java callers frictionless — no tracing / logging chain, no
 * ceremony.
 */
public final class WorkflowPlatformClient {

    private final HttpClient http;

    private final WorkerOperations workerOps;
    private final JobOperations jobOps;
    private final HeartbeatOperations heartbeatOps;
    private final ProcessInstanceOperations processInstanceOps;
    private final MessageOperations messageOps;
    private final SignalOperations signalOps;
    private final VariableConverter variableConverter;
    private final JobSourceMode mode;

    // -----------------------------------------------------------------
    // Constructors
    // -----------------------------------------------------------------

    /**
     * Builds a fully-wired client from configuration, with no HTTP
     * interceptors installed. Equivalent to
     * {@code new WorkflowPlatformClient(config, List.of())}.
     *
     * @param config non-null configuration
     */
    public WorkflowPlatformClient(WorkflowPlatformConfig config) {
        this(config, List.of());
    }

    /**
     * Builds a fully-wired client from configuration and the given
     * interceptor chain. Used by the Spring Boot auto-configuration to
     * inject tracing / logging cross-cuts alongside the SDK's own
     * headers.
     *
     * @param config       non-null configuration
     * @param interceptors non-null list of interceptors (may be empty)
     */
    public WorkflowPlatformClient(WorkflowPlatformConfig config, List<HttpInterceptor> interceptors) {
        Objects.requireNonNull(config, "config must not be null");
        Objects.requireNonNull(interceptors, "interceptors must not be null");

        this.http = HttpClient.builder()
                .baseUrl(config.getUrl())
                .apiVersion(config.getApiVersion())
                .apiKey(config.getApiKey())
                .environment(config.getEnvironment())
                .defaultTimeout(config.getDefaultTimeout())
                .retryPolicy(config.getRetryPolicy())
                .interceptors(interceptors)
                .build();

        this.workerOps = WorkerOperationsFactory.create(http);
        this.jobOps = JobOperationsFactory.create(http, config.getLongPollTimeout());
        this.heartbeatOps = HeartbeatOperationsFactory.create(http);
        this.processInstanceOps = ProcessInstanceOperationsFactory.create(http);
        this.messageOps = MessageOperationsFactory.create(http);
        this.signalOps = SignalOperationsFactory.create(http);
        this.variableConverter = new JacksonVariableConverter();
        this.mode = config.getMode();
    }

    // -----------------------------------------------------------------
    // Domain accessors
    // -----------------------------------------------------------------

    /** Returns the {@link WorkerOperations} facet (US-043). */
    public WorkerOperations worker() {
        return workerOps;
    }

    /** Returns the {@link JobOperations} facet (US-044..047). */
    public JobOperations job() {
        return jobOps;
    }

    /** Returns the {@link HeartbeatOperations} facet (US-048). */
    public HeartbeatOperations heartbeat() {
        return heartbeatOps;
    }

    /** Returns the {@link ProcessInstanceOperations} facet (US-072, US-075). */
    public ProcessInstanceOperations processInstance() {
        return processInstanceOps;
    }

    /** Returns the {@link MessageOperations} facet (US-073). */
    public MessageOperations message() {
        return messageOps;
    }

    /** Returns the {@link SignalOperations} facet (US-074). */
    public SignalOperations signal() {
        return signalOps;
    }

    /**
     * Returns the underlying HTTP client. Exposed for advanced use cases
     * (custom endpoints, integration tests inspecting request state) —
     * regular application code should call the typed operations facets
     * above instead.
     */
    public HttpClient getHttpClient() {
        return http;
    }

    /**
     * Creates a new {@link JobWorkerBuilder} pre-wired against this
     * client's operations and its default Jackson-backed variable
     * converter. Each call returns a fresh builder — instances are
     * single-use.
     *
     * <pre>
     * JobWorker worker = client.newJobWorker()
     *         .topic("payment-process")
     *         .handler(job -&gt; JobResult.complete())
     *         .open();
     * </pre>
     */
    public JobWorkerBuilder newJobWorker() {
        return new JobWorkerBuilder(jobOps, heartbeatOps, variableConverter, mode);
    }
}