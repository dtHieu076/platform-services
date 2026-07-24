package com.workflowplatform.sdk.transport;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Package-private helper responsible for turning path fragments and
 * parameter maps into fully-qualified {@link URI}s that the HTTP client
 * can dispatch.
 *
 * <p>
 * Handles two Platform-specific concerns:
 * <ul>
 * <li>the <b>base URL / API version split</b> chosen at
 * {@code PlatformConfig} level (URL = {@code https://host},
 * api-version = {@code v1}), so paths passed in the client layer
 * stay short (e.g. {@code "/sdk/jobs/fetch"}) and the version can
 * be swapped from configuration alone;</li>
 * <li>list-valued query parameters (e.g. {@code topicNames}), which
 * must be emitted as repeated {@code topicNames=A&topicNames=B}
 * entries to match how the backend controllers bind
 * {@code List<String>} request params.</li>
 * </ul>
 *
 * <p>
 * Not instantiable.
 */
final class HttpRequestBuilder {

    private HttpRequestBuilder() {
    }

    /**
     * Composes a full URI from a base URL, API version and a
     * version-relative path.
     *
     * <p>
     * Example:
     * 
     * <pre>
     *   buildUri("https://api.example.com", "v1", "/sdk/jobs/fetch", queryParams)
     *   →  https://api.example.com/api/v1/sdk/jobs/fetch?workerId=...
     * </pre>
     *
     * @param baseUrl     the host (no trailing slash requirement); never null
     * @param apiVersion  the API version segment (e.g. "v1"); never null
     * @param path        the version-relative path, MUST start with "/"; never null
     * @param queryParams map of query parameter names to values; may be null.
     *                    A {@code List} value is expanded into repeated
     *                    entries; a null value is silently dropped.
     */
    static URI buildUri(String baseUrl, String apiVersion, String path,
            Map<String, Object> queryParams) {
        if (baseUrl == null || apiVersion == null || path == null) {
            throw new IllegalArgumentException(
                    "baseUrl, apiVersion and path must not be null");
        }
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("path must start with '/'; got: " + path);
        }
        StringBuilder sb = new StringBuilder(stripTrailingSlash(baseUrl))
                .append("/api/")
                .append(apiVersion)
                .append(path);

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

    /**
     * Convenience overload that takes an already-composed base+version
     * URL. Used by tests that want to bypass the version segment logic.
     */
    static URI buildUri(String fullBaseUrl, String path,
            Map<String, Object> queryParams) {
        StringBuilder sb = new StringBuilder(stripTrailingSlash(fullBaseUrl)).append(path);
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

    // -----------------------------------------------------------------
    // Internals
    // -----------------------------------------------------------------

    private static Stream<String> flatten(String key, Object value) {
        if (value instanceof List<?> list) {
            return list.stream()
                    .filter(v -> v != null)
                    .map(v -> encode(key) + "=" + encode(String.valueOf(v)));
        }
        return Stream.of(encode(key) + "=" + encode(String.valueOf(value)));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}