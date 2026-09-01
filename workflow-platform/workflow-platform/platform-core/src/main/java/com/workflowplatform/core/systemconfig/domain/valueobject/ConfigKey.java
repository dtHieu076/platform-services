package com.workflowplatform.core.systemconfig.domain.valueobject;

import java.util.Objects;

public record ConfigKey(String value) {
    public ConfigKey {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Config key must not be blank");
        }
    }
}
