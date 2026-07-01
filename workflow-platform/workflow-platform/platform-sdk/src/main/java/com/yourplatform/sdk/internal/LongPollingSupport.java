package com.yourplatform.sdk.internal;

import java.time.Duration;

/** Package-private: computes the HTTP client timeout that must wrap a long-polling call. */
public final class LongPollingSupport {

    private static final Duration NETWORK_BUFFER = Duration.ofSeconds(5);
    private static final Duration SERVER_MAX_LONG_POLL = Duration.ofSeconds(60); // API spec: max 60000ms

    private LongPollingSupport() {
    }

    /** GET /sdk/jobs/fetch: HTTP timeout must exceed long_poll_ms, clamped to the server-side max. */
    public static Duration effectiveTimeout(Duration configuredTimeout, Long longPollMs) {
        if (longPollMs == null) {
            return configuredTimeout;
        }
        Duration requested = Duration.ofMillis(Math.min(longPollMs, SERVER_MAX_LONG_POLL.toMillis()));
        Duration withBuffer = requested.plus(NETWORK_BUFFER);
        return withBuffer.compareTo(configuredTimeout) > 0 ? withBuffer : configuredTimeout;
    }
}
