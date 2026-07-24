package com.reportplatform.core.incomingdata.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO ôm payload dạng JSON string (đã validate là well-formed ở tầng interfaces).
 * Domain không parse — chỉ giữ raw + size.
 */
public record DataPayload(String json, int sizeBytes) implements ValueObject {

    public static final int MAX_SIZE_BYTES = 10 * 1024 * 1024;  // 10MB

    public DataPayload {
        Objects.requireNonNull(json, "json");
        if (json.isBlank()) throw new IllegalArgumentException("payload json must not be blank");
        if (sizeBytes <= 0 || sizeBytes > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException("payload size 1.." + MAX_SIZE_BYTES + " bytes, got " + sizeBytes);
        }
    }

    public static DataPayload of(String json) {
        return new DataPayload(json, json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
    }
}
