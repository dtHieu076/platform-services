package com.reportplatform.core.shared.domain.vo;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO cho apiKeyPrefix — 12 ký tự đầu của raw API key, lưu plaintext để tra cứu.
 * Xem platform.security.crypto.ApiKeyGenerator.
 */
public record ApiKeyPrefix(String value) implements ValueObject {

    private static final int LENGTH = 12;

    public ApiKeyPrefix {
        Objects.requireNonNull(value, "ApiKeyPrefix value must not be null");
        if (value.length() != LENGTH) {
            throw new IllegalArgumentException(
                    "ApiKeyPrefix must be exactly " + LENGTH + " chars, got: " + value.length());
        }
    }

    public static ApiKeyPrefix of(String value) {
        return new ApiKeyPrefix(value);
    }

    public static ApiKeyPrefix fromRawKey(String rawKey) {
        Objects.requireNonNull(rawKey, "rawKey must not be null");
        if (rawKey.length() < LENGTH) {
            throw new IllegalArgumentException("rawKey too short to extract prefix");
        }
        return new ApiKeyPrefix(rawKey.substring(0, LENGTH));
    }

    @Override
    public String toString() {
        return value;
    }
}
