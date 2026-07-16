package com.yourplatform.sdk.spring.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Binds {@code workflow-platform.*} properties from {@code application.yml} /
 * {@code application.properties} into a typed configuration object
 * (US-060).
 *
 * <p>
 * Example:
 * 
 * <pre>
 * workflow-platform:
 *   url: https://api.company.com
 *   api-version: v1
 *   api-key: svc_payment.raw-secret
 *   environment: production
 *   default-timeout: 10s
 *   long-poll-timeout: 30s
 *   worker:
 *     service-name: payment-service
 *     pod-name: ${HOSTNAME:}
 *     version: ${APP_VERSION:1.0.0}
 *     zone: ${DEPLOY_ZONE:}
 *   retry:
 *     max-attempts: 3
 *     initial-backoff: 500ms
 *     multiplier: 2.0
 *     max-backoff: 30s
 *     jitter: 0.2
 * </pre>
 *
 * <p>
 * The {@code workflow-platform} prefix is chosen (over generic
 * {@code platform}) so a single service consuming multiple platforms —
 * Workflow, Report, Notification, AI — can bind each SDK's config
 * without namespace collision.
 *
 * <p>
 * All fields have sensible defaults except {@link #getUrl()} and
 * {@link #getApiKey()}, which the deploying operator MUST provide.
 */
@ConfigurationProperties(prefix = "workflow-platform")
public class WorkflowPlatformProperties {

    /**
     * Base URL of the Workflow Platform (e.g. {@code https://api.company.com}).
     * The API version segment is added automatically by the SDK — do
     * NOT include {@code /api/v1} here.
     */
    private String url;

    /**
     * API version segment appended to {@code url}. Defaults to
     * {@code v1}. Bump only when migrating to a new backend contract.
     */
    private String apiVersion = "v1";

    /**
     * Service credential in the form {@code clientId.rawSecret} issued
     * by {@code POST /services/{id}/credentials} on the Platform.
     * Anything else is rejected by the Platform's auth filter with a
     * 401 response — the SDK surfaces that as
     * {@code PlatformAuthException}.
     */
    private String apiKey;

    /**
     * Environment tag sent as the {@code X-Environment} HTTP header on
     * every request. Must match one of the environments registered on
     * the Platform (typically {@code dev} / {@code staging} /
     * {@code production}).
     */
    private String environment = "dev";

    /** Default per-request HTTP timeout. */
    private Duration defaultTimeout = Duration.ofSeconds(10);

    /**
     * Long-poll window requested by {@code fetch} calls. The SDK
     * automatically extends its HTTP timeout beyond this value to
     * accommodate network latency.
     */
    private Duration longPollTimeout = Duration.ofSeconds(30);

    /**
     * Nested {@code workflow-platform.worker.*} block carrying identity
     * hints that flow into the observability metadata on register
     * (Vòng 8 Lượt 1).
     */
    private final Worker worker = new Worker();

    /** Nested {@code workflow-platform.retry.*} block. */
    private final Retry retry = new Retry();

    /**
     * Transport mode used to receive Jobs from the Platform (Vòng 8 Lượt 2).
     * Accepted values: {@code http-long-poll} (default), {@code kafka} (V2 — not
     * yet implemented).
     */
    private String mode = "http-long-poll";

    // -----------------------------------------------------------------
    // Getters / Setters
    // -----------------------------------------------------------------

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
        this.apiVersion = apiVersion;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public Duration getDefaultTimeout() {
        return defaultTimeout;
    }

    public void setDefaultTimeout(Duration defaultTimeout) {
        this.defaultTimeout = defaultTimeout;
    }

    public Duration getLongPollTimeout() {
        return longPollTimeout;
    }

    public void setLongPollTimeout(Duration longPollTimeout) {
        this.longPollTimeout = longPollTimeout;
    }

    public Worker getWorker() {
        return worker;
    }

    public Retry getRetry() {
        return retry;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    // -----------------------------------------------------------------
    // Nested worker identity configuration (Vòng 8 Lượt 1)
    // -----------------------------------------------------------------

    /**
     * Identity hints that flow into the register metadata so operators
     * can identify running pods via {@code GET /api/v1/workers}.
     */
    public static class Worker {

        /**
         * Logical service name (e.g. "payment-service"). Also used as the
         * prefix of the auto-generated {@code workerId}.
         */
        private String serviceName;

        /**
         * Pod name / hostname. When left unset the SDK auto-detects the
         * local hostname.
         */
        private String podName;

        /** Service version tag (e.g. "1.0.0"). Optional. */
        private String version;

        /** Deployment zone / region. Optional. */
        private String zone;

        public String getServiceName() {
            return serviceName;
        }

        public void setServiceName(String serviceName) {
            this.serviceName = serviceName;
        }

        public String getPodName() {
            return podName;
        }

        public void setPodName(String podName) {
            this.podName = podName;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public String getZone() {
            return zone;
        }

        public void setZone(String zone) {
            this.zone = zone;
        }
    }

    // -----------------------------------------------------------------
    // Nested retry configuration
    // -----------------------------------------------------------------

    /**
     * Retry policy applied to every outbound HTTP call. See
     * {@code transport.retry.RetryPolicy} for behavior semantics.
     */
    public static class Retry {

        private int maxAttempts = 3;
        private Duration initialBackoff = Duration.ofMillis(500);
        private double multiplier = 2.0;
        private Duration maxBackoff = Duration.ofSeconds(30);
        private double jitter = 0.2;

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Duration getInitialBackoff() {
            return initialBackoff;
        }

        public void setInitialBackoff(Duration v) {
            this.initialBackoff = v;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public void setMultiplier(double multiplier) {
            this.multiplier = multiplier;
        }

        public Duration getMaxBackoff() {
            return maxBackoff;
        }

        public void setMaxBackoff(Duration v) {
            this.maxBackoff = v;
        }

        public double getJitter() {
            return jitter;
        }

        public void setJitter(double jitter) {
            this.jitter = jitter;
        }
    }
}