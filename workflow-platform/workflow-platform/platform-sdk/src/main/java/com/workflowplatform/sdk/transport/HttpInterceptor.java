package com.workflowplatform.sdk.transport;

import java.net.http.HttpRequest;

/**
 * SPI hook that lets add-on modules mutate every outbound
 * {@link HttpRequest} the SDK issues (e.g. inject W3C
 * {@code traceparent} headers, add custom auth tokens, ...).
 *
 * <p>
 * Interceptors are consulted in registration order after the SDK
 * has already attached its standard headers ({@code X-Api-Key},
 * {@code X-Environment}, {@code X-Correlation-Id}, {@code Content-Type},
 * {@code Accept}). This lets add-ons OVERRIDE the SDK's defaults if
 * they really need to, though such overrides should be rare.
 *
 * <p>
 * Implementations should NEVER modify the request body — the body
 * has already been serialized by the time {@link #beforeSend} is
 * called. They should also NEVER block; heavy work belongs in an
 * asynchronous listener, not in this hook.
 */
public interface HttpInterceptor {

    /**
     * Invoked once per outbound request, immediately before the HTTP
     * client sends it. Implementations mutate {@code requestBuilder}
     * in place; return values are ignored.
     */
    void beforeSend(HttpRequest.Builder requestBuilder);
}