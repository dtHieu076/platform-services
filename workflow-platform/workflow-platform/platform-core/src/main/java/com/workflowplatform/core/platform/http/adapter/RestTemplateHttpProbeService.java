package com.workflowplatform.core.platform.http.adapter;

import com.workflowplatform.core.platform.http.api.HttpProbeService;
import com.workflowplatform.core.platform.http.model.HttpProbeResult;
import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/** RestTemplate-based technical HTTP probe with bounded connect and read timeouts. */
public final class RestTemplateHttpProbeService implements HttpProbeService {
    private final Duration defaultTimeout;

    public RestTemplateHttpProbeService(Duration defaultTimeout) {
        this.defaultTimeout = requireTimeout(defaultTimeout);
    }

    @Override
    public HttpProbeResult probe(URI uri, Duration timeout) {
        URI requiredUri = requireHttpUri(uri);
        Duration effectiveTimeout = timeout == null ? defaultTimeout : requireTimeout(timeout);
        long startedAt = System.nanoTime();
        try {
            RestTemplate client = new RestTemplate(requestFactory(effectiveTimeout));
            var response = client.exchange(requiredUri, HttpMethod.GET, null, Void.class);
            Duration latency = elapsedSince(startedAt);
            int status = response.getStatusCode().value();
            return response.getStatusCode().is2xxSuccessful()
                    ? HttpProbeResult.success(status, latency)
                    : HttpProbeResult.httpFailure(status, latency);
        } catch (RuntimeException exception) {
            return HttpProbeResult.transportFailure(elapsedSince(startedAt));
        }
    }

    private SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        int timeoutMillis;
        try {
            timeoutMillis = Math.toIntExact(timeout.toMillis());
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("HTTP_PROBE_TIMEOUT_TOO_LARGE", exception);
        }
        if (timeoutMillis < 1) {
            throw new IllegalArgumentException("HTTP_PROBE_TIMEOUT_MUST_BE_AT_LEAST_ONE_MILLISECOND");
        }
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMillis);
        factory.setReadTimeout(timeoutMillis);
        return factory;
    }

    private Duration elapsedSince(long startedAt) {
        long elapsed = Math.max(0L, System.nanoTime() - startedAt);
        return Duration.ofNanos(elapsed);
    }

    private static URI requireHttpUri(URI uri) {
        URI required = Objects.requireNonNull(uri, "uri");
        String scheme = required.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("HTTP_PROBE_URI_SCHEME_NOT_ALLOWED");
        }
        if (required.getHost() == null || required.getHost().isBlank()) {
            throw new IllegalArgumentException("HTTP_PROBE_HOST_REQUIRED");
        }
        if (required.getUserInfo() != null) {
            throw new IllegalArgumentException("HTTP_PROBE_USER_INFO_NOT_ALLOWED");
        }
        return required;
    }

    private static Duration requireTimeout(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("HTTP_PROBE_TIMEOUT_MUST_BE_POSITIVE");
        }
        return timeout;
    }
}
