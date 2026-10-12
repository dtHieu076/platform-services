package com.workflowplatform.core.auditlog.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Sanitizer cho before_state / after_state JSON (BR-005). Tự động mask các field nhạy cảm trước khi
 * serialize.
 */
public final class AuditSnapshotSanitizer {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private static final Set<String> SENSITIVE_KEYWORDS =
      Set.of(
          "password",
          "currentpassword",
          "newpassword",
          "confirmpassword",
          "passwordhash",
          "secret",
          "clientsecret",
          "token",
          "accesstoken",
          "refreshtoken",
          "apikey",
          "authorization",
          "credential");

  private static final String REDACTED = "[REDACTED]";
  private static final String SERIALIZATION_ERROR = "{\"error\":\"JSON_SERIALIZATION_FAILED\"}";

  private AuditSnapshotSanitizer() {}

  /** Sanitize + serialize Map → JSON string. Trả về null nếu input null/empty. */
  public static String sanitizeToJson(Map<String, Object> data) {
    if (data == null || data.isEmpty()) {
      return null;
    }
    Map<String, Object> sanitized = sanitizeMap(data);
    try {
      return OBJECT_MAPPER.writeValueAsString(sanitized);
    } catch (JsonProcessingException e) {
      return SERIALIZATION_ERROR;
    }
  }

  /** Normalize raw JSON string (trim, null if blank). */
  public static String normalizeJson(String rawJson) {
    if (rawJson == null || rawJson.isBlank()) {
      return null;
    }
    return rawJson.trim();
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static Map<String, Object> sanitizeMap(Map<String, Object> input) {
    Map<String, Object> clean = new HashMap<>();
    for (Map.Entry<String, Object> entry : input.entrySet()) {
      String key = entry.getKey();
      Object value = entry.getValue();
      if (isSensitiveKey(key)) {
        clean.put(key, REDACTED);
      } else if (value instanceof Map<?, ?> nestedMap) {
        @SuppressWarnings("unchecked")
        Map<String, Object> typedMap = (Map<String, Object>) nestedMap;
        clean.put(key, sanitizeMap(typedMap));
      } else {
        clean.put(key, value);
      }
    }
    return clean;
  }

  private static boolean isSensitiveKey(String key) {
    if (key == null) {
      return false;
    }
    String normalized = key.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
    return SENSITIVE_KEYWORDS.contains(normalized);
  }
}
