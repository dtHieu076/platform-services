package com.yourplatform.sdk.config;

import java.time.Duration;
import lombok.Builder;
import lombok.Value;

/**
 * Configuration for {@link com.yourplatform.sdk.PlatformClient}.
 * url            base API URL, e.g. https://workflow.internal/api/v1
 * apiKey         value sent as X-Api-Key header
 * environment    value sent as X-Environment header (dev/staging/production)
 * timeout        default per-request timeout
 * longPollTimeout upper bound used when calling GET /sdk/jobs/fetch with long_poll_ms
 * retryPolicy    retry behaviour for transient failures (network errors / 5xx / 503 ENGINE_UNAVAILABLE)
 */
@Value
@Builder
public class PlatformConfig {

    String url;
    String apiKey;
    @Builder.Default
    String environment = "dev";
    @Builder.Default
    Duration timeout = Duration.ofSeconds(5);
    @Builder.Default
    Duration longPollTimeout = Duration.ofSeconds(30);
    @Builder.Default
    RetryPolicy retryPolicy = RetryPolicy.defaultPolicy();
}
