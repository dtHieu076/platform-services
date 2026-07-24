package com.workflowplatform.sdk.api;

import java.util.UUID;

/**
 * Thread-local storage for the correlation ID that ties together every
 * log line, HTTP call, and Zeebe command triggered while handling a
 * single logical business flow (US-070).
 *
 * <p>
 * The SDK reads {@link #current()} in three places:
 * <ul>
 * <li>outbound HTTP calls to the Platform automatically attach it as
 * the {@code X-Correlation-Id} header, letting operators join
 * SDK-side and Platform-side logs;</li>
 * <li>the built-in fetch loop stamps it on every incoming Job via
 * {@link Job#getCorrelationId()} so handlers can propagate it
 * into downstream service calls;</li>
 * <li>outbound {@code CompleteJobRequest}s automatically merge it
 * into the variables map under the key {@code "correlationId"} so
 * the next BPMN step inherits it (US-070 Scenario 5).</li>
 * </ul>
 *
 * <p>
 * <b>Correct usage (ALWAYS use try-with-resources):</b>
 * 
 * <pre>
 * try (var scope = CorrelationContext.set("abc-xyz-123")) {
 *     // Every log/http/complete call in this block carries "abc-xyz-123".
 *     handleJob(job);
 * }
 * // Auto-cleared here — even on exception.
 * </pre>
 *
 * <p>
 * <b>Never do this:</b>
 * 
 * <pre>
 * CorrelationContext.set("abc-xyz-123"); // returned Scope not stored
 * handleJob(job);
 * // Missing close() — leaks into the next job on this pooled thread.
 * </pre>
 *
 * <p>
 * <b>Propagating across thread boundaries.</b> ThreadLocal values are
 * NOT inherited by executor threads. Capture the current value on the
 * caller thread and re-establish it on the worker thread:
 * 
 * <pre>
 * String captured = CorrelationContext.current();
 * executor.submit(() -&gt; {
 *     try (var scope = CorrelationContext.set(captured)) {
 *         doWork();
 *     }
 * });
 * </pre>
 *
 * <p>
 * This class is intentionally free of any logging-framework dependency
 * (no SLF4J MDC). A separate adapter in {@code platform-sdk-spring}
 * mirrors the current value into MDC under the key
 * {@code "sdk.correlationId"} so log patterns can render it.
 *
 * <p>
 * Not instantiable.
 */
public final class CorrelationContext {

    /**
     * MDC key mirrored by the platform-sdk-spring integration. Exposed as
     * a constant so the adapter and any downstream logger appender agree
     * on the exact string.
     */
    public static final String MDC_KEY = "sdk.correlationId";

    /**
     * HTTP header name used by the SDK's HTTP client to propagate the
     * current value to the Platform and by the Platform to echo it back.
     * Kept consistent with the header written by the backend
     * {@code CorrelationIdFilter}.
     */
    public static final String HEADER_NAME = "X-Correlation-Id";

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private CorrelationContext() {
        // No instances.
    }

    // -----------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------

    /**
     * Returns the correlation ID currently bound to this thread, or
     * {@code null} if none has been set.
     */
    public static String current() {
        return HOLDER.get();
    }

    /**
     * Returns the current correlation ID if present, otherwise the given
     * fallback. Useful when the caller wants a defaulted value without
     * writing an explicit null-check.
     */
    public static String currentOr(String fallback) {
        String value = HOLDER.get();
        return value != null ? value : fallback;
    }

    // -----------------------------------------------------------------
    // Write (scoped)
    // -----------------------------------------------------------------

    /**
     * Binds the given correlation ID to the current thread and returns a
     * {@link Scope} that MUST be closed to restore the previous value.
     *
     * <p>
     * Nested calls are supported: closing an inner scope restores the
     * value that was current when that scope was opened, not the initial
     * empty state.
     *
     * <pre>
     * try (var outer = CorrelationContext.set("outer")) {
     *     // current() == "outer"
     *     try (var inner = CorrelationContext.set("inner")) {
     *         // current() == "inner"
     *     }
     *     // current() == "outer"
     * }
     * // current() == null (or whatever was set before "outer")
     * </pre>
     *
     * @param correlationId new value; may be null to explicitly bind a
     *                      null value in this scope (rarely useful, but
     *                      supported for symmetry)
     * @return a closeable scope; NEVER discard the return value
     */
    public static Scope set(String correlationId) {
        String previous = HOLDER.get();
        HOLDER.set(correlationId);
        return new Scope(previous);
    }

    /**
     * Ensures a correlation ID is bound on the current thread. If one is
     * already set, keeps it and returns a no-op scope. Otherwise binds a
     * freshly-generated UUID.
     *
     * <p>
     * Handy when the SDK dispatches a job whose Zeebe record already
     * carried a correlation ID versus one that did not.
     *
     * @return a closeable scope; NEVER discard the return value
     */
    public static Scope setIfAbsent() {
        return setIfAbsent(UUID.randomUUID().toString());
    }

    /**
     * Ensures a correlation ID is bound on the current thread. If one is
     * already set, keeps it. Otherwise binds the given value.
     *
     * @param fallback value to bind when nothing is currently bound; may
     *                 be null
     * @return a closeable scope; NEVER discard the return value
     */
    public static Scope setIfAbsent(String fallback) {
        String existing = HOLDER.get();
        if (existing != null) {
            // Already set — return a no-op scope that restores the same value.
            return new Scope(existing);
        }
        HOLDER.set(fallback);
        return new Scope(null);
    }

    // -----------------------------------------------------------------
    // Test-only helper
    // -----------------------------------------------------------------

    /**
     * Removes any correlation ID bound to the current thread.
     *
     * <p>
     * <b>Do not call this from production code.</b> Production callers
     * should always use {@link #set(String)} with try-with-resources; the
     * {@link Scope#close()} method is responsible for cleanup. This method
     * exists solely so unit tests can guarantee a clean starting state
     * regardless of what the previous test left behind.
     */
    public static void clearForTesting() {
        HOLDER.remove();
    }

    // -----------------------------------------------------------------
    // Scope
    // -----------------------------------------------------------------

    /**
     * Handle returned by {@link CorrelationContext#set(String)} that
     * restores the previous correlation ID when closed.
     *
     * <p>
     * Instances are NOT thread-safe: each {@code Scope} must be closed
     * on the same thread that opened it. Passing one across threads is a
     * bug.
     *
     * <p>
     * Safe to close more than once; subsequent calls are a no-op.
     */
    public static final class Scope implements AutoCloseable {

        private final String previous;
        private boolean closed;

        Scope(String previous) {
            this.previous = previous;
            this.closed = false;
        }

        /**
         * Restores the correlation ID that was current when this scope
         * was opened. Idempotent.
         */
        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            if (previous == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(previous);
            }
        }
    }
}