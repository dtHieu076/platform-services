package com.workflowplatform.sdk.transport;

import com.workflowplatform.sdk.api.CorrelationContext;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.transport.retry.RetryExecutor;
import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import com.workflowplatform.sdk.transport.serialization.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List; // NEW: Bổ sung import List
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The SDK's single outbound HTTP entry point.
 *
 * <p>
 * Every {@code client/*Operations} implementation calls this class
 * for its dispatch; nothing else in the SDK opens sockets directly.
 * Consolidating transport concerns here keeps three cross-cutting
 * behaviors in one place:
 * <ul>
 * <li>every request carries the standard SDK headers
 * ({@code X-Api-Key}, {@code X-Environment},
 * {@code X-Correlation-Id}, {@code Content-Type});</li>
 * <li>every response passes through {@link HttpResponseParser}, so the
 * envelope contract is enforced in exactly one place;</li>
 * <li>every request is retried according to the configured
 * {@link RetryPolicy}, with a single well-tested backoff
 * implementation.</li>
 * </ul>
 *
 * <p>
 * Instances are thread-safe and expected to be shared across the
 * whole {@code WorkflowPlatformClient}. Constructing a fresh HttpClient
 * per request would defeat JDK connection pooling.
 */
public final class HttpClient {

    private final java.net.http.HttpClient delegate;

    private final String baseUrl;
    private final String apiVersion;
    private final String apiKey;
    private final String environment;
    private final Duration defaultTimeout;
    private final RetryPolicy retryPolicy;

    // NEW: Thay đổi 1 - Thêm field
    private final List<HttpInterceptor> interceptors;

    // -----------------------------------------------------------------
    // Construction
    // -----------------------------------------------------------------

    private HttpClient(Builder b) {
        this.baseUrl = Objects.requireNonNull(b.baseUrl, "baseUrl must not be null");
        this.apiVersion = Objects.requireNonNull(b.apiVersion, "apiVersion must not be null");
        this.apiKey = b.apiKey; // may be null on health-check style calls
        this.environment = Objects.requireNonNull(b.environment, "environment must not be null");
        this.defaultTimeout = Objects.requireNonNull(b.defaultTimeout, "defaultTimeout must not be null");
        this.retryPolicy = Objects.requireNonNull(b.retryPolicy, "retryPolicy must not be null");

        // NEW: Thay đổi 1 - Inject qua Builder
        this.interceptors = b.interceptors == null
                ? List.of()
                : List.copyOf(b.interceptors);

        this.delegate = java.net.http.HttpClient.newBuilder()
                .connectTimeout(defaultTimeout)
                .followRedirects(java.net.http.HttpClient.Redirect.NEVER)
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Public API — GET
    // -----------------------------------------------------------------

    /**
     * Performs a GET against the given path (relative to the API version
     * segment), unwrapping the response envelope into the requested
     * data type.
     *
     * @param path           the version-relative path (must start with "/")
     * @param queryParams    optional map of query parameters; a List value
     *                       is expanded into repeated params
     * @param responseType   the type to unwrap {@code data} into; use
     *                       {@code Void.class} for endpoints without a body
     * @param requestTimeout per-call timeout; null falls back to the
     *                       default configured timeout
     * @param <T>            the response type
     */
    public <T> T get(String path,
            Map<String, Object> queryParams,
            Class<T> responseType,
            Duration requestTimeout) {
        Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
        URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, queryParams);
        HttpRequest request = baseRequest(uri, timeout).GET().build();
        return dispatch(request, responseType);
    }

    /** Convenience overload without a custom timeout. */
    public <T> T get(String path, Map<String, Object> queryParams, Class<T> responseType) {
        return get(path, queryParams, responseType, null);
    }

    // -----------------------------------------------------------------
    // Public API — POST
    // -----------------------------------------------------------------

    /**
     * Performs a POST with a JSON body, unwrapping the response envelope
     * into the requested data type.
     *
     * @param path           the version-relative path (must start with "/")
     * @param body           the request body; null becomes an empty JSON object
     * @param responseType   the type to unwrap {@code data} into; use
     *                       {@code Void.class} for endpoints without a body
     * @param requestTimeout per-call timeout; null falls back to the
     *                       default configured timeout
     * @param <T>            the response type
     */
    public <T> T post(String path,
            Object body,
            Class<T> responseType,
            Duration requestTimeout) {
        Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
        URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, null);
        String json = body == null ? "{}" : JsonMapper.writeValueAsString(body);
        HttpRequest request = baseRequest(uri, timeout)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return dispatch(request, responseType);
    }

    /** Convenience overload without a custom timeout. */
    public <T> T post(String path, Object body, Class<T> responseType) {
        return post(path, body, responseType, null);
    }

    // -----------------------------------------------------------------
    // Public API — DELETE (used by unregister-worker style endpoints)
    // -----------------------------------------------------------------

    public <T> T delete(String path, Class<T> responseType, Duration requestTimeout) {
        Duration timeout = requestTimeout != null ? requestTimeout : defaultTimeout;
        URI uri = HttpRequestBuilder.buildUri(baseUrl, apiVersion, path, null);
        HttpRequest request = baseRequest(uri, timeout).DELETE().build();
        return dispatch(request, responseType);
    }

    // -----------------------------------------------------------------
    // Internal dispatch
    // -----------------------------------------------------------------

    private <T> T dispatch(HttpRequest request, Class<T> responseType) {
        RetryExecutor executor = new RetryExecutor(
                retryPolicy,
                ex -> HttpResponseParser.isRetryable(ex, retryPolicy.getRetryableErrorCodes()));

        return executor.execute(() -> sendOnce(request, responseType));
    }

    private <T> T sendOnce(HttpRequest request, Class<T> responseType) {
        try {
            HttpResponse<String> response = delegate.send(request, HttpResponse.BodyHandlers.ofString());
            return HttpResponseParser.parse(response, responseType);
        } catch (IOException ex) {
            // Network I/O failure — wrap as transport-level PlatformException
            // so RetryExecutor's isRetryable predicate sees httpStatus=-1
            // and retries.
            throw new PlatformException(
                    "Transport error calling " + request.uri() + ": " + ex.getMessage(), ex);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new PlatformException(
                    "Interrupted while calling " + request.uri(), ie);
        }
    }

    // -----------------------------------------------------------------
    // Headers
    // -----------------------------------------------------------------

    /**
     * Builds a request builder with the SDK's standard headers already
     * attached. Callers only need to add the verb-specific bits (body,
     * verb, ...).
     */
    private HttpRequest.Builder baseRequest(URI uri, Duration timeout) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Environment", environment)
                .header(CorrelationContext.HEADER_NAME, resolveCorrelationId());

        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-Api-Key", apiKey);
        }

        // NEW: Thay đổi 2 - invoke interceptor chain
        for (HttpInterceptor interceptor : interceptors) {
            interceptor.beforeSend(builder);
        }

        return builder;
    }

    /**
     * Returns the correlation ID for the outgoing request:
     * the value currently bound to {@link CorrelationContext}, or a
     * freshly-generated UUID if none is bound. Callers that want a
     * predictable ID should wrap their call in
     * {@code try (var scope = CorrelationContext.set(...))}.
     */
    private String resolveCorrelationId() {
        String bound = CorrelationContext.current();
        return bound != null ? bound : UUID.randomUUID().toString();
    }

    // -----------------------------------------------------------------
    // Getters for tests
    // -----------------------------------------------------------------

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

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    public static final class Builder {

        private String baseUrl;
        private String apiVersion = "v1";
        private String apiKey;
        private String environment = "dev";
        private Duration defaultTimeout = Duration.ofSeconds(10);
        private RetryPolicy retryPolicy = RetryPolicy.defaultPolicy();

        // NEW: Thay đổi 3 - Thêm field
        private List<HttpInterceptor> interceptors;

        private Builder() {
        }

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

        // NEW: Thay đổi 3 - Thêm setter
        public Builder interceptors(List<HttpInterceptor> interceptors) {
            this.interceptors = interceptors;
            return this;
        }

        public HttpClient build() {
            return new HttpClient(this);
        }
    }
}