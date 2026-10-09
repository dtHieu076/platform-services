package com.workflowplatform.sdk.spring.tracing;

import com.workflowplatform.sdk.transport.HttpInterceptor;
import java.net.http.HttpRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HttpInterceptor của SDK, inject span context OpenTelemetry hiện tại vào mọi request HTTP đi ra
 * dưới dạng header W3C {@code traceparent} / {@code tracestate}.
 *
 * <p>Được đăng ký tự động như Spring bean khi OpenTelemetry có trên classpath. HttpClient của SDK
 * tự gom mọi bean kiểu {@link HttpInterceptor} vào chain của nó, developer không cần wire gì thêm.
 *
 * <p>Class này chỉ là adapter mỏng — logic tính header nằm ở {@link OpenTelemetryIntegration}, dùng
 * chung code path với phía extract của JobDispatcher, để hai chiều không bị lệch nhau.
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
      return;
    }
    headers.forEach(requestBuilder::header);
    if (LOG.isTraceEnabled()) {
      LOG.trace("Injected trace headers: {}", headers.keySet());
    }
  }
}
