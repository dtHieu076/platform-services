package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Locale;

public enum HealthStatus {
    UP,
    DEGRADED,
    DOWN;

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static HealthStatus from(String value) {
        if (value == null || value.isBlank()) {
            return UP;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
