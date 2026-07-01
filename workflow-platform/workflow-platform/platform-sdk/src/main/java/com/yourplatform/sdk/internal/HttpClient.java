package com.yourplatform.sdk.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.sdk.config.PlatformConfig;
import com.yourplatform.sdk.config.RetryPolicy;
import com.yourplatform.sdk.exception.PlatformAuthException;
import com.yourplatform.sdk.exception.PlatformException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Package-private transport layer. Wraps java.net.http.HttpClient, attaches
 * X-Api-Key / X-Environment / Content-Type headers, retries transient failures
 * per {@link RetryPolicy}, and unwraps the {success,data,error,meta} envelope
 * from API spec Â§1.3 â€” returning the "data" node or throwing PlatformException.
 */
public final class HttpClient {

    private final java.net.http.HttpClient delegate;
    private final PlatformConfig config;

    public HttpClient(PlatformConfig config) {
        this.config = config;
        this.delegate = java.net.http.HttpClient.newBuilder()
                .connectTimeout(config.getTimeout())
                .build();
    }

    public JsonNode get(String path, Map<String, Object> queryParams) {
        return get(path, queryParams, config.getTimeout());
    }

    public JsonNode get(String path, Map<String, Object> queryParams, Duration requestTimeout) {
        URI uri = RequestBuilder.buildUri(config.getUrl(), path, queryParams);
        HttpRequest request = baseRequest(uri, requestTimeout).GET().build();
        return executeWithRetry(request);
    }

    public JsonNode post(String path, Object body) {
        URI uri = RequestBuilder.buildUri(config.getUrl(), path, null);
        String json = body == null ? "{}" : JsonMapper.writeValueAsString(body);
        HttpRequest request = baseRequest(uri, config.getTimeout())
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return executeWithRetry(request);
    }

    private HttpRequest.Builder baseRequest(URI uri, Duration timeout) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("X-Environment", config.getEnvironment());
        if (config.getApiKey() != null) {
            builder.header("X-Api-Key", config.getApiKey());
        }
        return builder;
    }

    private JsonNode executeWithRetry(HttpRequest request) {
        RetryPolicy retry = config.getRetryPolicy();
        List<Exception> failures = new ArrayList<>();

        for (int attempt = 1; attempt <= retry.getMaxAttempts(); attempt++) {
            try {
                HttpResponse<String> response = delegate.send(request, HttpResponse.BodyHandlers.ofString());
                return handleResponse(response);
            } catch (PlatformAuthException authEx) {
                throw authEx; // never retry auth failures
            } catch (PlatformException apiEx) {
                if (!isRetryable(apiEx) || attempt == retry.getMaxAttempts()) {
                    throw apiEx;
                }
                failures.add(apiEx);
            } catch (IOException | InterruptedException ioEx) {
                if (attempt == retry.getMaxAttempts()) {
                    throw new PlatformException("Request failed after " + attempt + " attempt(s): " + request.uri(), ioEx);
                }
                failures.add(ioEx);
            }
            sleepBackoff(retry, attempt);
        }
        throw new PlatformException("Unreachable retry state for " + request.uri(),
                failures.isEmpty() ? null : failures.get(failures.size() - 1));
    }

    private JsonNode handleResponse(HttpResponse<String> response) {
        JsonNode root = JsonMapper.readTree(response.body() == null || response.body().isBlank() ? "{}" : response.body());
        boolean success = root.path("success").asBoolean(response.statusCode() < 300);

        if (success) {
            return root.path("data");
        }

        JsonNode error = root.path("error");
        String code = error.path("code").asText("UNKNOWN_ERROR");
        String message = error.path("message").asText("Request failed with HTTP " + response.statusCode());
        List<Object> details = JsonMapper.convert(error.path("details"), List.class) != null
                ? JsonMapper.convert(error.path("details"), List.class)
                : List.of();

        if (response.statusCode() == 401 || response.statusCode() == 403) {
            throw new PlatformAuthException(response.statusCode(), code, message);
        }
        throw new PlatformException(response.statusCode(), code, message, details);
    }

    private boolean isRetryable(PlatformException e) {
        // 503 ENGINE_UNAVAILABLE and 409 lock-contention codes are worth a retry; 4xx validation errors are not.
        return e.getHttpStatus() == 503
                || "ENGINE_UNAVAILABLE".equals(e.getErrorCode())
                || "JOB_DEADLINE_EXCEEDED".equals(e.getErrorCode());
    }

    private void sleepBackoff(RetryPolicy retry, int attempt) {
        try {
            Thread.sleep(retry.getBackoff().toMillis() * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
