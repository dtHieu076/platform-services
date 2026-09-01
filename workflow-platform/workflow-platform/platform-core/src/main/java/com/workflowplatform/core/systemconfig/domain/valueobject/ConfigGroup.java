package com.workflowplatform.core.systemconfig.domain.valueobject;

import java.util.Objects;

public record ConfigGroup(String value) {
    public static final ConfigGroup INFRASTRUCTURE = new ConfigGroup("infrastructure");
    public static final ConfigGroup ENGINE = new ConfigGroup("engine");
    public static final ConfigGroup SECURITY = new ConfigGroup("security");
    public static final ConfigGroup COMMUNICATION = new ConfigGroup("communication");

    public ConfigGroup {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Config group must not be blank");
        }
    }

    public boolean isInfrastructure() {
        return INFRASTRUCTURE.equals(this);
    }
}
