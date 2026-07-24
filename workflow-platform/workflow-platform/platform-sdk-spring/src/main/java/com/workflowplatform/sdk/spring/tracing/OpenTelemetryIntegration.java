package com.workflowplatform.sdk.spring.tracing;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapSetter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;

/**
 * Adapter that opts the SDK into OpenTelemetry distributed tracing
 * when the OpenTelemetry API is present on the classpath (US-070).
 *
 * <p>
 * The API-only artifact ({@code io.opentelemetry:opentelemetry-api})
 * is enough to compile against — the actual SDK implementation is
 * provided by whichever OpenTelemetry SDK the consumer chose (typically
 * autoconfigured by their Spring Boot starter or the Java agent).
 *
 * <p>
 * <b>Two roles:</b>
 * <ol>
 * <li><b>Extract</b> — read a W3C {@code traceparent} header from
 * inbound context (used by {@code JobDispatcher} to continue an
 * existing trace when the Job carries one);</li>
 * <li><b>Inject</b> — write a {@code traceparent} header into
 * outbound requests (used by {@link TracingHttpInterceptor}).</li>
 * </ol>
 *
 * <p>
 * All operations are no-ops when the SDK is running with a
 * {@link OpenTelemetry#noop() no-op OpenTelemetry} instance, so the
 * SDK still works fine in test environments that don't wire a real
 * tracer.
 */
public final class OpenTelemetryIntegration {

    private static final Logger LOG = LoggerFactory.getLogger(OpenTelemetryIntegration.class);

    /** Instrumentation library name used when opening SDK-owned spans. */
    public static final String TRACER_NAME = "com.workflowplatform.sdk";

    private final OpenTelemetry openTelemetry;
    private final Tracer tracer;

    public OpenTelemetryIntegration(OpenTelemetry openTelemetry) {
        this.openTelemetry = Objects.requireNonNull(openTelemetry, "openTelemetry must not be null");
        this.tracer = openTelemetry.getTracer(TRACER_NAME);
        LOG.debug("OpenTelemetryIntegration initialized (provider: {})",
                openTelemetry.getClass().getSimpleName());
    }

    public OpenTelemetry getOpenTelemetry() {
        return openTelemetry;
    }

    public Tracer getTracer() {
        return tracer;
    }

    // -----------------------------------------------------------------
    // Inject — used by TracingHttpInterceptor
    // -----------------------------------------------------------------

    /**
     * Injects the currently-active span's context into the given
     * mutable header map, using the W3C {@code traceparent} /
     * {@code tracestate} format. No-op if no span is active.
     */
    public void inject(Map<String, String> headers) {
        openTelemetry.getPropagators()
                .getTextMapPropagator()
                .inject(Context.current(), headers, MAP_SETTER);
    }

    // -----------------------------------------------------------------
    // Extract — used by JobDispatcher (future enhancement)
    // -----------------------------------------------------------------

    /**
     * Extracts a span context from the given header map, returning the
     * {@link Context} to make current before invoking the handler.
     * Returns the root context when no {@code traceparent} is present.
     */
    public Context extract(Map<String, String> headers) {
        return openTelemetry.getPropagators()
                .getTextMapPropagator()
                .extract(Context.current(), headers, MAP_GETTER);
    }

    /** Returns the trace id of the active span, or null if none. */
    public String currentTraceId() {
        SpanContext ctx = Span.current().getSpanContext();
        return ctx.isValid() ? ctx.getTraceId() : null;
    }

    // -----------------------------------------------------------------
    // TextMap adapters
    // -----------------------------------------------------------------

    private static final TextMapSetter<Map<String, String>> MAP_SETTER = (carrier, key, value) -> {
        if (carrier != null) {
            carrier.put(key, value);
        }
    };

    private static final TextMapGetter<Map<String, String>> MAP_GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(Map<String, String> carrier) {
            return carrier == null ? java.util.Collections.emptyList() : carrier.keySet();
        }

        @Override
        public String get(Map<String, String> carrier, String key) {
            return carrier == null ? null : carrier.get(key);
        }
    };
}