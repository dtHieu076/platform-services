package com.workflowplatform.sdk.client;

import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import com.workflowplatform.sdk.worker.config.JobSourceMode;
import java.time.Duration;
import java.util.Objects;

/**
 * Immutable configuration for a {@link WorkflowPlatformClient}.
 *
 * <p>
 * Built once at application startup, typically from environment
 * variables or Spring Boot properties (see the {@code platform-sdk-spring}
 * auto-configuration in Vòng 7).
 *
 * <p>
 * URL structure follows the "base URL + API version" pattern chosen
 * for the SDK: the {@link #getUrl()} carries the host, and
 * {@link #getApiVersion()} is composed by the SDK's request builder
 * into {@code {url}/api/{apiVersion}/...}. Consumers therefore never
 * need to hard-code the {@code /api/v1/} prefix.
 *
 * <p>
 * Example:
 * 
 * <pre>
 * WorkflowPlatformConfig config = WorkflowPlatformConfig.builder()
 *         .url("https://api.example.com")
 *         .apiVersion("v1")
 *         .apiKey("svc_xxx.rawSecret")
 *         .environment("production")
 *         .defaultTimeout(Duration.ofSeconds(10))
 *         .longPollTimeout(Duration.ofSeconds(30))
 *         .retryPolicy(RetryPolicy.defaultPolicy())
 *         .build();
 *
 * WorkflowPlatformClient client = new WorkflowPlatformClient(config);
 * </pre>
 */
public final class WorkflowPlatformConfig {

    private final String url;
    private final String apiVersion;
    private final String apiKey;
    private final String environment;
    private final Duration defaultTimeout;
    private final Duration longPollTimeout;
    private final RetryPolicy retryPolicy;
    private final JobSourceMode mode;

    private WorkflowPlatformConfig(Builder b) {
        this.url = Objects.requireNonNull(b.url, "url must not be null");
        this.apiVersion = Objects.requireNonNull(b.apiVersion, "apiVersion must not be null");
        this.apiKey = b.apiKey; // may be null for anonymous health probes
        this.environment = Objects.requireNonNull(b.environment, "environment must not be null");
        this.defaultTimeout = Objects.requireNonNull(b.defaultTimeout, "defaultTimeout must not be null");
        this.longPollTimeout = Objects.requireNonNull(b.longPollTimeout, "longPollTimeout must not be null");
        this.retryPolicy = Objects.requireNonNull(b.retryPolicy, "retryPolicy must not be null");
        this.mode = Objects.requireNonNull(b.mode, "mode must not be null");
        if (defaultTimeout.isNegative() || defaultTimeout.isZero()) {
            throw new IllegalArgumentException("defaultTimeout must be positive");
        }
        if (longPollTimeout.isNegative() || longPollTimeout.isZero()) {
            throw new IllegalArgumentException("longPollTimeout must be positive");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------

    public String getUrl() {
        return url;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getEnvironment() {
        return environment;
    }

    public Duration getDefaultTimeout() {
        return defaultTimeout;
    }

    public Duration getLongPollTimeout() {
        return longPollTimeout;
    }

    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    public JobSourceMode getMode() {
        return mode;
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private String url;
        private String apiVersion = "v1";
        private String apiKey;
        private String environment = "dev";
        private Duration defaultTimeout = Duration.ofSeconds(10);
        private Duration longPollTimeout = Duration.ofSeconds(30);
        private RetryPolicy retryPolicy = RetryPolicy.defaultPolicy();
        private JobSourceMode mode = JobSourceMode.HTTP_LONG_POLL;

        private Builder() {
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder apiVersion(String apiVersion) {
            this.apiVersion = apiVersion;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder environment(String environment) {
            this.environment = environment;
            return this;
        }

        public Builder defaultTimeout(Duration defaultTimeout) {
            this.defaultTimeout = defaultTimeout;
            return this;
        }

        public Builder longPollTimeout(Duration longPollTimeout) {
            this.longPollTimeout = longPollTimeout;
            return this;
        }

        public Builder retryPolicy(RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public Builder mode(JobSourceMode mode) {
            this.mode = mode;
            return this;
        }

        public WorkflowPlatformConfig build() {
            return new WorkflowPlatformConfig(this);
        }
    }
}