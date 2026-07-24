package com.workflowplatform.core.infrastructure.http;

import java.time.Duration;
import java.util.Map;

/**
 * Generic outbound HTTP client used for: REST-polling service health checks
 * (UC-39), SSO connection testing (UC-52), notification channel test sends
 * (UC-57), and webhook delivery (UC-68).
 */
public interface HttpProbeService {

    record ProbeResult(boolean success, int statusCode, long latencyMs, String errorMessage) {}

    /** Performs a simple GET probe against the given URL. */
    ProbeResult get(String url, Duration timeout);

    /** Performs a POST with a JSON body and the given headers (e.g. HMAC signature). */
    ProbeResult postJson(String url, String jsonBody, Map<String, String> headers, Duration timeout);
}
