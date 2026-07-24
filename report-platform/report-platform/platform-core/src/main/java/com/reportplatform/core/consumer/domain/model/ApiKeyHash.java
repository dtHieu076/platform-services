package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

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
