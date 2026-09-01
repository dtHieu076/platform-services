package com.workflowplatform.core.systemconfig.domain.valueobject;

public record ConfigVersion(int value) {
    public ConfigVersion {
        if (value < 1) {
            throw new IllegalArgumentException("Config version must be at least 1");
        }
    }

    public ConfigVersion next() {
        return new ConfigVersion(value + 1);
    }
}
