package com.workflowplatform.sdk.transport;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.transport.serialization.JsonMapper;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Parse envelope. Route exception: 401/403 → PlatformAuthException, còn lại → PlatformException.
 */
final class HttpResponseParser {

  static final Set<Integer> RETRYABLE_HTTP_STATUS_CODES = Set.of(429, 500, 502, 503, 504);
  private static final Set<String> AUTH_ERROR_CODES =
      Set.of(
          "INVALID_API_KEY",
          "CREDENTIAL_EXPIRED",
          "UNAUTHENTICATED",
          "SERVICE_NOT_AUTHORIZED",
          "ACCESS_DENIED");

  private HttpResponseParser() {}

  static <T> T parse(HttpResponse<String> response, Class<T> dataType) {
    int status = response.statusCode();
    String body = response.body();

    if (dataType == String.class && body != null) {
      String trimmed = body.trim();
      if (trimmed.startsWith("<") || !trimmed.startsWith("{")) {
        if (status >= 400) {
          throw new PlatformException(status, "ERROR_RESPONSE", body, List.of());
        }
        return dataType.cast(body);
      }
    }

    JsonNode root;
    try {
      root = JsonMapper.readTree(body == null ? "{}" : body);
    } catch (RuntimeException ex) {
      if (status >= 400) {
        throw new PlatformException(
            status,
            "MALFORMED_RESPONSE",
            "Server returned HTTP " + status + " with an unparseable body",
            List.of());
      }
      throw ex;
    }

    boolean success = root.path("success").asBoolean(status < 300);

    if (success) {
      if (dataType == Void.class) {
        return null;
      }
      JsonNode data = root.path("data");
      return JsonMapper.treeToValue(data, dataType);
    }

    JsonNode error = root.path("error");
    String code = error.path("code").asText("UNKNOWN_ERROR");
    String message = error.path("message").asText("Request failed with HTTP " + status);

    List<Object> details = new ArrayList<>();
    if (error.has("details") && error.get("details").isArray()) {
      error.get("details").forEach(node -> details.add(JsonMapper.treeToValue(node, Object.class)));
    }

    if (AUTH_ERROR_CODES.contains(code) || status == 401 || status == 403) {
      throw new PlatformAuthException(status, code, message);
    }

    throw new PlatformException(status, code, message, details);
  }

  /**
   * Trả true nếu {@link PlatformException} an toàn để retry, dựa trên HTTP status hoặc error code
   * nằm trong tập retryable cho trước. Dùng bởi retry executor.
   */
  static boolean isRetryable(PlatformException ex, Set<String> retryableErrorCodes) {
    if (ex instanceof PlatformAuthException) {
      return false;
    }
    int status = ex.getHttpStatus();
    if (status == -1) {
      return true;
    }
    if (RETRYABLE_HTTP_STATUS_CODES.contains(status)) {
      return true;
    }
    return retryableErrorCodes.contains(ex.getErrorCode());
  }
}
