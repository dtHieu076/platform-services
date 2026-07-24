package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO chứa hash của raw API key. Domain KHÔNG biết raw key.
 * Hash sinh ở tầng infrastructure qua {@code ApiKeyHasher} port.
 */
public record ApiKeyHash(String value) implements ValueObject {
    public ApiKeyHash {
        Objects.requireNonNull(value, "ApiKeyHash value must not be null");
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("ApiKeyHash length must be 1..255");
        }
    }
    public static ApiKeyHash of(String v) { return new ApiKeyHash(v); }
    @Override public String toString() { return "<hash>"; }
}
