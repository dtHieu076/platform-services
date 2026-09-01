package com.workflowplatform.core.platform.http.model;

import java.time.Duration;
import java.util.Objects;

/** Immutable technical result of one HTTP probe. */
public record HttpProbeResult(
        boolean success,
        int statusCode,
        Duration latency,
        String errorCode) {

    public HttpProbeResult {
        if (statusCode < 0 || statusCode > 599) {
            throw new IllegalArgumentException("HTTP_PROBE_STATUS_OUT_OF_RANGE");
        }
        latency = Objects.requireNonNull(latency, "latency");
        if (latency.isNegative()) {
            throw new IllegalArgumentException("HTTP_PROBE_LATENCY_MUST_NOT_BE_NEGATIVE");
        }
        errorCode = normalize(errorCode);
        if (success && (statusCode < 200 || statusCode >= 300)) {
            throw new IllegalArgumentException("SUCCESSFUL_HTTP_PROBE_REQUIRES_2XX_STATUS");
        }
        if (success && errorCode != null) {
            throw new IllegalArgumentException("SUCCESSFUL_HTTP_PROBE_MUST_NOT_HAVE_ERROR");
        }
    }

    public static HttpProbeResult success(int statusCode, Duration latency) {
        return new HttpProbeResult(true, statusCode, latency, null);
    }

    public static HttpProbeResult httpFailure(int statusCode, Duration latency) {
        return new HttpProbeResult(false, statusCode, latency, "HTTP_STATUS_NOT_SUCCESSFUL");
    }

    public static HttpProbeResult transportFailure(Duration latency) {
        return new HttpProbeResult(false, 0, latency, "HTTP_TRANSPORT_FAILURE");
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
