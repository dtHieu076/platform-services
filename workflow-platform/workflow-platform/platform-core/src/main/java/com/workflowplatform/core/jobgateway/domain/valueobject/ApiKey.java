package com.workflowplatform.core.jobgateway.domain.valueobject;

import java.util.Objects;

public record ApiKey(String value) {
    public ApiKey {
        Objects.requireNonNull(value, "apiKey");
        value = value.trim();
        if (value.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be blank");
        }
    }

    public static ApiKey of(String value) {
        return new ApiKey(value);
    }
}
