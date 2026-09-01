package com.workflowplatform.core.shared.domain.valueobject;

import java.util.Objects;

public record Reason(String value) {
    public Reason {
        Objects.requireNonNull(value, "reason");
        value = value.trim();
        if (value.length() < 10 || value.length() > 2000) {
            throw new IllegalArgumentException("reason must be between 10 and 2000 characters");
        }
    }

    public static Reason of(String value) {
        return new Reason(value);
    }
}
