package com.reportplatform.sdk.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.sdk.config.ReportPlatformConfig;
import com.reportplatform.sdk.exception.ReportPlatformAuthException;
import com.reportplatform.sdk.exception.ReportPlatformException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpClient {
    private final java.net.http.HttpClient client;
    private final ReportPlatformConfig config;

    public HttpClient(ReportPlatformConfig config) {
        this.config = config;
        this.client = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(config.getTimeoutMs()))
                .build();
    }

    public <T> T get(String path, Class<T> responseType) {
        return execute(path, "GET", null, responseType);
    }

    public <T> T post(String path, Object body, Class<T> responseType) {
        return execute(path, "POST", body, responseType);
    }

    private <T> T execute(String path, String method, Object body, Class<T> responseType) {
        int maxAttempts = config.getRetryPolicy().getMaxAttempts();
        long backoff = config.getRetryPolicy().getInitialBackoffMs();
        double multiplier = config.getRetryPolicy().getMultiplier();

        Exception lastError = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String url = config.getBaseUrl() + path;
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofMillis(config.getTimeoutMs()))
                        .header("X-Api-Key", config.getApiKey())
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json");

                if (method.equals("POST")) {
                    String bodyStr = body == null ? "{}" : JsonMapper.get().writeValueAsString(body);
                    builder.POST(HttpRequest.BodyPublishers.ofString(bodyStr));
                } else {
                    builder.GET();
                }

                HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();

                if (status == 401 || status == 403) {
                    throw new ReportPlatformAuthException("Authentication failed with status " + status);
                }

                if (status >= 400) {
                    JsonNode errorNode = JsonMapper.get().readTree(response.body());
                    String errorCode = errorNode.has("errorCode") ? errorNode.get("errorCode").asText() : "SERVER_ERROR";
                    String message = errorNode.has("message") ? errorNode.get("message").asText() : "Request failed";
                    throw new ReportPlatformException(errorCode, message);
                }

                JsonNode rootNode = JsonMapper.get().readTree(response.body());
                if (rootNode.has("success") && rootNode.has("data")) {
                    return JsonMapper.get().treeToValue(rootNode.get("data"), responseType);
                }

                return JsonMapper.get().readValue(response.body(), responseType);
            } catch (ReportPlatformException e) {
                throw e; 
            } catch (Exception e) {
                lastError = e;
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(backoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new ReportPlatformException("CLIENT_ERROR", "Execution interrupted", ie);
                    }
                    backoff *= multiplier;
                }
            }
        }
        throw new ReportPlatformException("CLIENT_ERROR", "Execution failed after " + maxAttempts + " attempts",
                lastError);
    }
}
