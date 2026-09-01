package com.workflowplatform.core.jobgateway.domain.valueobject;

import java.util.Objects;

public record WorkerId(String value) {
    public WorkerId {
        Objects.requireNonNull(value, "workerId");
        value = value.trim();
        if (value.isBlank() || value.length() > 128) {
            throw new IllegalArgumentException("invalid workerId");
        }
    }

    public static WorkerId of(String value) {
        return new WorkerId(value);
    }
}
