package com.workflowplatform.core.systemconfig.domain.valueobject;

import java.util.Objects;

public record ConfigValue(String value) {
    public ConfigValue {
        Objects.requireNonNull(value, "value");
    }

    public String masked(boolean secret, boolean includeSecrets) {
        if (!secret || includeSecrets) {
            return value;
        }
        return "******";
    }
}
