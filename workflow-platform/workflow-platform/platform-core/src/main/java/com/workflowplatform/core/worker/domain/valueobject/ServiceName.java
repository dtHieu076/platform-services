package com.workflowplatform.core.worker.domain.valueobject;

public record ServiceName(String value) {
    public ServiceName {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("SERVICE_NAME_TOO_LONG");
            }
        }
    }
    public static ServiceName of(String value) { return value == null || value.isBlank() ? null : new ServiceName(value); }
}
