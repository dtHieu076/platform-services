package com.workflowplatform.sdk.transport;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Build URI từ baseUrl + apiVersion + path + query params. Xử lý list-valued query param (repeated
 * entries).
 */
final class HttpRequestBuilder {

  private HttpRequestBuilder() {}

  static URI buildUri(
      String baseUrl, String apiVersion, String path, Map<String, Object> queryParams) {
    if (baseUrl == null || apiVersion == null || path == null) {
      throw new IllegalArgumentException("baseUrl, apiVersion and path must not be null");
    }
    if (!path.startsWith("/")) {
      throw new IllegalArgumentException("path must start with '/'; got: " + path);
    }
    StringBuilder sb =
        new StringBuilder(stripTrailingSlash(baseUrl))
            .append("/api/")
            .append(apiVersion)
            .append(path);

    if (queryParams != null && !queryParams.isEmpty()) {
      String query =
          queryParams.entrySet().stream()
              .filter(e -> e.getValue() != null)
              .flatMap(e -> flatten(e.getKey(), e.getValue()))
              .collect(Collectors.joining("&"));
      if (!query.isEmpty()) {
        sb.append('?').append(query);
      }
    }

    return URI.create(sb.toString());
  }

  static URI buildUri(String fullBaseUrl, String path, Map<String, Object> queryParams) {
    StringBuilder sb = new StringBuilder(stripTrailingSlash(fullBaseUrl)).append(path);
    if (queryParams != null && !queryParams.isEmpty()) {
      String query =
          queryParams.entrySet().stream()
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
