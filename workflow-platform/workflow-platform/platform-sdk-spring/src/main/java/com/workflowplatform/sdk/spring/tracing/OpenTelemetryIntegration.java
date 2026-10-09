package com.workflowplatform.sdk.spring.tracing;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapSetter;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter để SDK tham gia distributed tracing của OpenTelemetry khi API OpenTelemetry có trên
 * classpath.
 *
 * <p>Chỉ cần artifact API ({@code io.opentelemetry:opentelemetry-api}) là đủ để compile.
 * Implementation thật do consumer tự chọn (thường qua Spring Boot starter hoặc Java agent).
 *
 * <p>Class này có 2 vai trò: đọc header {@code traceparent} từ context đi vào (để dispatcher nối
 * tiếp trace có sẵn khi Job mang theo), và ghi header {@code traceparent} vào request đi ra (qua
 * {@link TracingHttpInterceptor}).
 *
 * <p>Nếu SDK chạy với {@link OpenTelemetry#noop()} thì mọi thao tác thành no-op, nên test không cần
 * wire tracer thật vẫn chạy bình thường.
 */
public final class OpenTelemetryIntegration {

  private static final Logger LOG = LoggerFactory.getLogger(OpenTelemetryIntegration.class);

  /** Tên instrumentation library dùng khi mở span của SDK. */
  public static final String TRACER_NAME = "com.workflowplatform.sdk";

  private final OpenTelemetry openTelemetry;
  private final Tracer tracer;

  public OpenTelemetryIntegration(OpenTelemetry openTelemetry) {
    this.openTelemetry = Objects.requireNonNull(openTelemetry, "openTelemetry must not be null");
    this.tracer = openTelemetry.getTracer(TRACER_NAME);
    LOG.debug(
        "OpenTelemetryIntegration initialized (provider: {})",
        openTelemetry.getClass().getSimpleName());
  }

  public OpenTelemetry getOpenTelemetry() {
    return openTelemetry;
  }

  public Tracer getTracer() {
    return tracer;
  }

  // --- Inject: ghi trace context ra ngoài, TracingHttpInterceptor dùng ---

  /**
   * Ghi context của span đang active vào map header (định dạng W3C {@code traceparent} / {@code
   * tracestate}). Không có span nào active thì không làm gì.
   */
  public void inject(Map<String, String> headers) {
    openTelemetry
        .getPropagators()
        .getTextMapPropagator()
        .inject(Context.current(), headers, MAP_SETTER);
  }

  // --- Extract: đọc trace context từ ngoài vào, JobDispatcher dùng (tính năng tương lai) ---

  /**
   * Đọc span context từ map header và trả về {@link Context} để set làm current trước khi gọi
   * handler. Không có {@code traceparent} thì trả về root context.
   */
  public Context extract(Map<String, String> headers) {
    return openTelemetry
        .getPropagators()
        .getTextMapPropagator()
        .extract(Context.current(), headers, MAP_GETTER);
  }

  /** Trả trace id của span đang active, hoặc null nếu không có. */
  public String currentTraceId() {
    SpanContext ctx = Span.current().getSpanContext();
    return ctx.isValid() ? ctx.getTraceId() : null;
  }

  // --- Adapter cho TextMap ---

  private static final TextMapSetter<Map<String, String>> MAP_SETTER =
      (carrier, key, value) -> {
        if (carrier != null) {
          carrier.put(key, value);
        }
      };

  private static final TextMapGetter<Map<String, String>> MAP_GETTER =
      new TextMapGetter<>() {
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
