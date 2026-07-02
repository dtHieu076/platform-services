package com.yourplatform.sdk.internal;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Package-private helper: builds URIs with encoded query params (supports repeated params for arrays). */
public final class RequestBuilder {

    private RequestBuilder() {
    }

    public static URI buildUri(String baseUrl, String path, Map<String, Object> queryParams) {
        StringBuilder sb = new StringBuilder(stripTrailingSlash(baseUrl)).append(path);

        if (queryParams != null && !queryParams.isEmpty()) {
            String query = queryParams.entrySet().stream()
                    .filter(e -> e.getValue() != null)
                    .flatMap(e -> flatten(e.getKey(), e.getValue()))
                    .collect(Collectors.joining("&"));
            if (!query.isEmpty()) {
                sb.append('?').append(query);
            }
        }
        return URI.create(sb.toString());
    }

    private static java.util.stream.Stream<String> flatten(String key, Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(v -> encode(key) + "=" + encode(String.valueOf(v)));
        }
        return java.util.stream.Stream.of(encode(key) + "=" + encode(String.valueOf(value)));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
