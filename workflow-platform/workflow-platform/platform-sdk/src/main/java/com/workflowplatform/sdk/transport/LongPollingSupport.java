package com.workflowplatform.sdk.transport;

import java.time.Duration;

/**
 * Small utility that computes the HTTP client timeout to use for calls
 * that carry a Zeebe-style {@code longPollMs} parameter, most notably
 * {@code GET /sdk/jobs/fetch} (US-044).
 *
 * <p>
 * <b>Why this matters.</b> If the HTTP client timeout is shorter than
 * the long-poll window the server is holding the request open for, the
 * client aborts before the server can send a response — an easy mistake
 * that manifests as sporadic {@code SocketTimeoutException}s. This helper
 * makes the correct math explicit: the HTTP timeout must always exceed
 * the requested long-poll window by a network buffer, and must never
 * exceed the platform's server-side cap.
 *
 * <p>
 * Not instantiable.
 */
public final class LongPollingSupport {

    /**
     * Server-side maximum long-poll window advertised by the backend
     * (see backend {@code JobGatewayController.fetchJobs} — long_poll_ms
     * is silently capped there). Kept here so client-side callers cannot
     * accidentally request more.
     */
    public static final Duration SERVER_MAX_LONG_POLL = Duration.ofSeconds(60);

    /**
     * Extra time added on top of the long-poll window to absorb network
     * latency between "server sent response" and "client parsed response".
     */
    public static final Duration NETWORK_BUFFER = Duration.ofSeconds(5);

    private LongPollingSupport() {
    }

    /**
     * Returns the HTTP client timeout to use for a request whose
     * long-poll window is {@code longPollMs}.
     *
     * <p>
     * Formula:
     * 
     * <pre>
     *   requested = min(longPollMs, SERVER_MAX_LONG_POLL)
     *   effective = max(configuredTimeout, requested + NETWORK_BUFFER)
     * </pre>
     *
     * @param configuredTimeout the caller's default HTTP timeout
     *                          (typically {@code PlatformConfig.timeout});
     *                          never null
     * @param longPollMs        the requested long-poll window; null means "no
     *                          long polling" and returns {@code configuredTimeout}
     *                          unchanged
     * @return an HTTP timeout guaranteed to be long enough
     */
    public static Duration effectiveTimeout(Duration configuredTimeout, Long longPollMs) {
        if (configuredTimeout == null) {
            throw new IllegalArgumentException("configuredTimeout must not be null");
        }
        if (longPollMs == null) {
            return configuredTimeout;
        }
        long cappedMs = Math.min(longPollMs, SERVER_MAX_LONG_POLL.toMillis());
        Duration requested = Duration.ofMillis(Math.max(0L, cappedMs));
        Duration withBuffer = requested.plus(NETWORK_BUFFER);
        return withBuffer.compareTo(configuredTimeout) > 0 ? withBuffer : configuredTimeout;
    }
}