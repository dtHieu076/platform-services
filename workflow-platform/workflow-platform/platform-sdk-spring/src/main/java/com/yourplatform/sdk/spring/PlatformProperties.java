package com.yourplatform.sdk.spring;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds application.yml/properties under prefix "platform" to build a
 * PlatformConfig.
 *
 * platform:
 * url: https://workflow.internal/api/v1
 * api-key: svc_xxx
 * environment: production
 * timeout: 5s
 * long-poll-timeout: 30s
 * retry:
 * max-attempts: 3
 * backoff: 500ms
 */
@ConfigurationProperties(prefix = "platform")
public class PlatformProperties {

    /**
     * Base URL of the Workflow Platform API, e.g. https://workflow.internal/api/v1
     */
    private String url;

    /** 
     * X-Api-Key issued to this satellite service (POST /services/:id/credentials).
     */
    private String apiKey;

    /** X-Environment header value: dev / staging / production. */
    private String environment = "dev";

    /** Default request timeout. */
    private Duration timeout = Duration.ofSeconds(5);

    /** long_poll_ms used by GET /sdk/jobs/fetch (capped at 60s server-side). */
    private Duration longPollTimeout = Duration.ofSeconds(30);

    private final Retry retry = new Retry();

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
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

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public Duration getLongPollTimeout() {
        return longPollTimeout;
    }

    public void setLongPollTimeout(Duration longPollTimeout) {
        this.longPollTimeout = longPollTimeout;
    }

    public Retry getRetry() {
        return retry;
    }

    public static class Retry {
        private int maxAttempts = 3;
        private Duration backoff = Duration.ofMillis(500);

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Duration getBackoff() {
            return backoff;
        }

        public void setBackoff(Duration backoff) {
            this.backoff = backoff;
        }
    }
}
