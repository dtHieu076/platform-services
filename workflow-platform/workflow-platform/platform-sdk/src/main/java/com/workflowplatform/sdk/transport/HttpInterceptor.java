package com.workflowplatform.sdk.transport;

import java.net.http.HttpRequest;

/**
 * SPI hook để thêm header vào mọi outbound request (VD: TracingHttpInterceptor inject traceparent).
 */
public interface HttpInterceptor {
  void beforeSend(HttpRequest.Builder requestBuilder);
}
