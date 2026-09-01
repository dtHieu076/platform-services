package com.workflowplatform.core.auditlog.domain.valueobject;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Value Object quản lý dữ liệu JSONB before_state / after_state.
 * Tích hợp chốt chặn tự động che giấu (Sanitization) các trường nhạy cảm theo chuẩn BR-005.
 */
public record AuditSnapshot(String jsonValue) {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Set<String> SENSITIVE_KEYWORDS = Set.of(
            "password", "currentpassword", "newpassword", "confirmpassword",
            "passwordhash", "secret", "clientsecret", "token", "accesstoken",
            "refreshtoken", "apikey", "authorization", "credential");

    public static AuditSnapshot empty() {
        return new AuditSnapshot(null);
    }

    public static AuditSnapshot fromMap(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return new AuditSnapshot(null);
        }
        Map<String, Object> sanitized = sanitizeMap(data);
        try {
            return new AuditSnapshot(OBJECT_MAPPER.writeValueAsString(sanitized));
        } catch (JsonProcessingException e) {
            return new AuditSnapshot("{\"error\":\"JSON_SERIALIZATION_FAILED\"}");
        }
    }

    public static AuditSnapshot of(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return new AuditSnapshot(null);
        }
        return new AuditSnapshot(rawJson.trim());
    }

    private static Map<String, Object> sanitizeMap(Map<String, Object> input) {
        Map<String, Object> clean = new HashMap<>();
        for (Map.Entry<String, Object> entry : input.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (isSensitiveKey(key)) {
                clean.put(key, "[REDACTED]");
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
        if (key == null)
            return false;
        String normalized = key.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
        return SENSITIVE_KEYWORDS.contains(normalized);
    }
}