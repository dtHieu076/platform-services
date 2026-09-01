package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Objects;

public record ApiKeyHash(String value) {
    public ApiKeyHash {
        Objects.requireNonNull(value, "apiKeyHash");
        if (value.isBlank()) {
            throw new IllegalArgumentException("apiKeyHash must not be blank");
        }
    }

    public static ApiKeyHash of(String value) {
        return new ApiKeyHash(value);
    }
}
