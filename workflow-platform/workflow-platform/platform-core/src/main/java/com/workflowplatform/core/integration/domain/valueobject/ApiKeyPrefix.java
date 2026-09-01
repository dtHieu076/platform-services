package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Objects;

public record ApiKeyPrefix(String value) {
    public ApiKeyPrefix {
        Objects.requireNonNull(value, "apiKeyPrefix");
        if (value.length() < 4 || value.length() > 32) {
            throw new IllegalArgumentException("apiKeyPrefix must be 4-32 characters");
        }
    }

    public static ApiKeyPrefix of(String value) {
        return new ApiKeyPrefix(value);
    }
}
