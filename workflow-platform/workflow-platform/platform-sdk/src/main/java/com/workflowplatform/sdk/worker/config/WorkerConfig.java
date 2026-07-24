package com.workflowplatform.sdk.worker.config;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable configuration for a single
 * {@link com.workflowplatform.sdk.worker.JobWorker}
 * (US-053).
 *
 * <p>
 * Every worker has exactly one WorkerConfig, built via the fluent
 * {@link com.workflowplatform.sdk.worker.JobWorkerBuilder}. Once created, no
 * field can be changed — start a new worker if you need different
 * settings.
 *
 * <p>
 * <b>Field semantics:</b>
 * <ul>
 * <li><b>workerId</b> — the identity used by the Platform to correlate
 * fetches, heartbeats, completes. Must be unique per worker
 * instance; the SDK generates a detailed default in the format
 * {@code {serviceName}-{shortHostname}-{uuid8}}.</li>
 * <li><b>serviceName</b> — logical service name (e.g. "payment-service"),
 * propagated into the metadata block on register.</li>
 * <li><b>podName</b> — hostname / K8s pod name, used for identifying
 * the running instance.</li>
 * <li><b>version</b> — service version tag (e.g. "1.0.0"), useful for
 * Blue-Green / Canary observability.</li>
 * <li><b>zone</b> — deployment zone or region (optional).</li>
 * <li><b>topics</b> — one or more topic names to fetch jobs for.</li>
 * <li><b>maxJobsActive</b> — the ceiling of the thread pool + fetch
 * loop backpressure (US-068).</li>
 * <li><b>jobTimeoutMs</b> — how long the worker asks the Platform to
 * lock each activated job.</li>
 * <li><b>longPollTimeout</b> — Zeebe-style long-polling window.</li>
 * <li><b>pollInterval</b> — how often the fetch loop re-polls when
 * the previous fetch returned NO jobs and long-polling is disabled.</li>
 * </ul>
 */
public final class WorkerConfig {

    private final String workerId;
    private final String serviceName;
    private final String podName;
    private final String version;
    private final String zone;
    private final List<String> topics;
    private final int maxJobsActive;
    private final long jobTimeoutMs;
    private final Duration longPollTimeout;
    private final Duration pollInterval;

    private WorkerConfig(Builder b) {
        this.workerId = Objects.requireNonNull(b.workerId, "workerId must not be null");
        this.serviceName = b.serviceName;
        this.podName = b.podName;
        this.version = b.version;
        this.zone = b.zone;
        this.topics = List.copyOf(Objects.requireNonNull(b.topics, "topics must not be null"));
        this.maxJobsActive = b.maxJobsActive;
        this.jobTimeoutMs = b.jobTimeoutMs;
        this.longPollTimeout = Objects.requireNonNull(b.longPollTimeout, "longPollTimeout must not be null");
        this.pollInterval = Objects.requireNonNull(b.pollInterval, "pollInterval must not be null");
        validate();
    }

    private void validate() {
        if (workerId.isBlank()) {
            throw new IllegalArgumentException("workerId must not be blank");
        }
        if (topics.isEmpty()) {
            throw new IllegalArgumentException("topics must not be empty");
        }
        if (maxJobsActive <= 0) {
            throw new IllegalArgumentException(
                    "maxJobsActive must be positive, got: " + maxJobsActive);
        }
        if (jobTimeoutMs <= 0) {
            throw new IllegalArgumentException(
                    "jobTimeoutMs must be positive, got: " + jobTimeoutMs);
        }
        if (longPollTimeout.isNegative() || longPollTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "longPollTimeout must be positive, got: " + longPollTimeout);
        }
        if (pollInterval.isNegative()) {
            throw new IllegalArgumentException(
                    "pollInterval must be non-negative, got: " + pollInterval);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------

    public String getWorkerId() {
        return workerId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getPodName() {
        return podName;
    }

    public String getVersion() {
        return version;
    }

    public String getZone() {
        return zone;
    }

    public List<String> getTopics() {
        return topics;
    }

    public int getMaxJobsActive() {
        return maxJobsActive;
    }

    public long getJobTimeoutMs() {
        return jobTimeoutMs;
    }

    public Duration getLongPollTimeout() {
        return longPollTimeout;
    }

    public Duration getPollInterval() {
        return pollInterval;
    }

    /**
     * Builds the metadata map sent to the Platform on
     * {@code POST /workers/register} (Vòng 8 Lượt 1). Returns an
     * immutable map; keys with null values are excluded so the Platform
     * receives only the fields the operator actually configured.
     */
    public Map<String, Object> toMetadata() {
        Map<String, Object> md = new LinkedHashMap<>();
        if (serviceName != null)
            md.put("serviceName", serviceName);
        if (podName != null)
            md.put("podName", podName);
        if (version != null)
            md.put("version", version);
        if (zone != null)
            md.put("zone", zone);
        md.put("startedAt", java.time.Instant.now().toString());
        md.put("sdkVersion", sdkVersion());
        return Collections.unmodifiableMap(md);
    }

    /**
     * Returns the SDK artifact version read from the JAR manifest, or
     * {@code "unknown"} when running from an unpacked classpath (typical
     * during development). Kept package-visible so tests can override.
     */
    static String sdkVersion() {
        String v = WorkerConfig.class.getPackage().getImplementationVersion();
        return v != null ? v : "unknown";
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private String workerId;
        private String serviceName;
        private String podName;
        private String version;
        private String zone;
        private List<String> topics = List.of();
        private int maxJobsActive = 10;
        private long jobTimeoutMs = 300_000L;
        private Duration longPollTimeout = Duration.ofSeconds(30);
        private Duration pollInterval = Duration.ofSeconds(1);

        private Builder() {
        }

        public Builder workerId(String workerId) {
            this.workerId = workerId;
            return this;
        }

        public Builder serviceName(String serviceName) {
            this.serviceName = serviceName;
            return this;
        }

        public Builder podName(String podName) {
            this.podName = podName;
            return this;
        }

        public Builder version(String version) {
            this.version = version;
            return this;
        }

        public Builder zone(String zone) {
            this.zone = zone;
            return this;
        }

        public Builder topics(List<String> topics) {
            this.topics = topics;
            return this;
        }

        public Builder maxJobsActive(int maxJobsActive) {
            this.maxJobsActive = maxJobsActive;
            return this;
        }

        public Builder jobTimeoutMs(long jobTimeoutMs) {
            this.jobTimeoutMs = jobTimeoutMs;
            return this;
        }

        public Builder longPollTimeout(Duration longPollTimeout) {
            this.longPollTimeout = longPollTimeout;
            return this;
        }

        public Builder pollInterval(Duration pollInterval) {
            this.pollInterval = pollInterval;
            return this;
        }

        public WorkerConfig build() {
            return new WorkerConfig(this);
        }
    }
}