package com.workflowplatform.sdk.transport;

import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.api.transport.CorrelationContext;
import com.workflowplatform.sdk.transport.retry.RetryExecutor;
import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import com.workflowplatform.sdk.transport.serialization.JsonMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Wrapper quanh java.net.http.HttpClient. Tự động thêm headers chuẩn (X-Api-Key, X-Environment,
 * X-Correlation-Id, Content-Type, Accept). Chạy interceptor chain trước khi gửi. Có get(), post(),
 * delete() — unwrap envelope qua HttpResponseParser.
 */
public final class HttpClient {

  private final java.net.http.HttpClient delegate;

  private final String baseUrl;
  private final String apiVersion;
  private final String apiKey;
  private final String environment;
  private final Duration defaultTimeout;
  private final RetryPolicy retryPolicy;
  private final List<HttpInterceptor> interceptors;

  private HttpClient(Builder b) {
    this.baseUrl = Objects.requireNonNull(b.baseUrl, "baseUrl must not be null");
    this.apiVersion = Objects.requireNonNull(b.apiVersion, "apiVersion must not be null");
    this.apiKey = b.apiKey;
    this.environment = Objects.requireNonNull(b.environment, "environment must not be null");
    this.defaultTimeout =
        Objects.requireNonNull(b.defaultTimeout, "defaultTimeout must not be null");
    this.retryPolicy = Objects.requireNonNull(b.retryPolicy, "retryPolicy must not be null");
    this.interceptors = b.interceptors == null ? List.of() : List.copyOf(b.interceptors);
    this.delegate =
        java.net.http.HttpClient.newBuilder()
            .connectTimeout(defaultTimeout)
            .followRedirects(java.net.http.HttpClient.Redirect.NEVER)
            .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  // --- Public API — GET ---

  public <T> T get(
      String path,
      Map<String, Object> queryParams,
      Class<T> responseType,
      Duration requestTimeout) {
    Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
    URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, queryParams);
    HttpRequest request = baseRequest(uri, timeout).GET().build();
    return dispatch(request, responseType);
  }

  /** Overload tiện dụng, không cần timeout riêng. */
  public <T> T get(String path, Map<String, Object> queryParams, Class<T> responseType) {
    return get(path, queryParams, responseType, null);
  }

  // --- Public API — POST ---

  public <T> T post(String path, Object body, Class<T> responseType, Duration requestTimeout) {
    Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
    URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, null);
    String json = body == null ? "{}" : JsonMapper.writeValueAsString(body);
    HttpRequest request =
        baseRequest(uri, timeout).POST(HttpRequest.BodyPublishers.ofString(json)).build();
    return dispatch(request, responseType);
  }

  /** Overload tiện dụng, không cần timeout riêng. */
  public <T> T post(String path, Object body, Class<T> responseType) {
    return post(path, body, responseType, null);
  }

  // --- Public API — DELETE (dùng cho endpoint kiểu unregister-worker) ---

  public <T> T delete(String path, Class<T> responseType, Duration requestTimeout) {
    Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
    URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, null);
    HttpRequest request = baseRequest(uri, timeout).DELETE().build();
    return dispatch(request, responseType);
  }

  // --- Dispatch nội bộ ---

  private <T> T dispatch(HttpRequest request, Class<T> responseType) {
    RetryExecutor executor =
        new RetryExecutor(
            retryPolicy,
            ex -> HttpResponseParser.isRetryable(ex, retryPolicy.getRetryableErrorCodes()));

    return executor.execute(() -> sendOnce(request, responseType));
  }

  private <T> T sendOnce(HttpRequest request, Class<T> responseType) {
    try {
      HttpResponse<String> response = delegate.send(request, HttpResponse.BodyHandlers.ofString());
      return HttpResponseParser.parse(response, responseType);
    } catch (IOException ex) {
      throw new PlatformException(
          "Transport error calling " + request.uri() + ": " + ex.getMessage(), ex);
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
      throw new PlatformException("Interrupted while calling " + request.uri(), ie);
    }
  }

  // --- Header ---

  /**
   * Dựng request builder với sẵn các header chuẩn của SDK. Caller chỉ cần thêm phần riêng theo verb
   * (body, method...).
   */
  private HttpRequest.Builder baseRequest(URI uri, Duration timeout) {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder(uri)
            .timeout(timeout)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("X-Environment", environment)
            .header(CorrelationContext.HEADER_NAME, resolveCorrelationId());

    if (apiKey != null && !apiKey.isBlank()) {
      builder.header("X-Api-Key", apiKey);
    }

    for (HttpInterceptor interceptor : interceptors) {
      interceptor.beforeSend(builder);
    }

    return builder;
  }

  /**
   * Trả correlation ID cho request đi ra: giá trị đang bind trong {@link CorrelationContext}, hoặc
   * UUID mới nếu chưa bind. Caller muốn ID cố định thì nên bọc call trong {@code try (var scope =
   * CorrelationContext.set(...))}.
   */
  private String resolveCorrelationId() {
    String bound = CorrelationContext.current();
    return bound != null ? bound : UUID.randomUUID().toString();
  }

  // --- Getter cho test ---

  public String getBaseUrl() {
    return baseUrl;
  }

  public String getApiVersion() {
    return apiVersion;
  }

  public String getEnvironment() {
    return environment;
  }

  public Duration getDefaultTimeout() {
    return defaultTimeout;
  }

  public RetryPolicy getRetryPolicy() {
    return retryPolicy;
  }

  // --- Builder ---

  public static final class Builder {

    private String baseUrl;
    private String apiVersion = "v1";
    private String apiKey;
    private String environment = "dev";
    private Duration defaultTimeout = Duration.ofSeconds(10);
    private RetryPolicy retryPolicy = RetryPolicy.defaultPolicy();
    private List<HttpInterceptor> interceptors;

    private Builder() {}

    public Builder baseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
      return this;
    }

    public Builder apiVersion(String apiVersion) {
      this.apiVersion = apiVersion;
      return this;
    }

    public Builder apiKey(String apiKey) {
      this.apiKey = apiKey;
      return this;
    }

    public Builder environment(String environment) {
      this.environment = environment;
      return this;
    }

    public Builder defaultTimeout(Duration defaultTimeout) {
      this.defaultTimeout = defaultTimeout;
      return this;
    }

    public Builder retryPolicy(RetryPolicy retryPolicy) {
      this.retryPolicy = retryPolicy;
      return this;
    }

    public Builder interceptors(List<HttpInterceptor> interceptors) {
      this.interceptors = interceptors;
      return this;
    }

    public HttpClient build() {
      return new HttpClient(this);
    }
  }
}
