package com.workflowplatform.core.integration.domain.valueobject;

import java.util.Locale;

public enum ServiceStatus {
    INACTIVE,
    ACTIVE,
    SUSPENDED,
    DELETED;

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ServiceStatus from(String value) {
        if (value == null || value.isBlank()) {
            return INACTIVE;
        }
        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
