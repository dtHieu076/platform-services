package com.workflowplatform.sdk.spring.tracing;

import com.workflowplatform.sdk.transport.HttpInterceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * SDK {@link HttpInterceptor} that injects the current OpenTelemetry
 * span context into every outbound HTTP request as W3C
 * {@code traceparent} / {@code tracestate} headers (US-070 Scenario 7).
 *
 * <p>
 * Registered as a Spring bean whenever OpenTelemetry is on the
 * classpath. The SDK's {@code HttpClient} composes any beans of type
 * {@link HttpInterceptor} into its own interceptor chain, so no
 * further wiring is required from the developer.
 *
 * <p>
 * The interceptor is a thin adapter — the actual header math lives
 * in {@link OpenTelemetryIntegration}, which mirrors the code path used
 * by the extract side (JobDispatcher). Keeping them in one place
 * prevents the two directions from drifting.
 */
public final class TracingHttpInterceptor implements HttpInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(TracingHttpInterceptor.class);

    private final OpenTelemetryIntegration otel;

    public TracingHttpInterceptor(OpenTelemetryIntegration otel) {
        this.otel = Objects.requireNonNull(otel, "otel must not be null");
    }

    @Override
    public void beforeSend(HttpRequest.Builder requestBuilder) {
        Map<String, String> headers = new HashMap<>(4);
        otel.inject(headers);
        if (headers.isEmpty()) {
            return; // No active span — nothing to propagate.
        }
        headers.forEach(requestBuilder::header);
        if (LOG.isTraceEnabled()) {
            LOG.trace("Injected trace headers: {}", headers.keySet());
        }
    }
}