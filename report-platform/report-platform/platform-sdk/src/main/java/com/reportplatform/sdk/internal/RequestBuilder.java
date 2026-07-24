package com.reportplatform.sdk.internal;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.http.HttpRequest;
import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * Lightweight helper to build JSON HttpRequest with standard headers used by
 * SDK.
 */
public class RequestBuilder {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static HttpRequest buildJsonRequest(String url, String method, String apiKey, String tenantId, Object body,
            int timeoutMs) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json");

        if (apiKey != null)
            b.header("X-Api-Key", apiKey);
        if (tenantId != null)
            b.header("X-Tenant-Id", tenantId);

        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)) {
            String bodyStr = body == null ? "{}" : MAPPER.writeValueAsString(body);
            if ("PUT".equalsIgnoreCase(method))
                b.PUT(HttpRequest.BodyPublishers.ofString(bodyStr));
            else
                b.POST(HttpRequest.BodyPublishers.ofString(bodyStr));
        } else {
            b.GET();
        }

        return b.build();
    }

    public static String toJson(Object obj) throws Exception {
        return MAPPER.writeValueAsString(obj);
    }
}
