package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ManualOperationReason(String value) {
    public ManualOperationReason {
        Objects.requireNonNull(value, "reason");
        if (value != null) {
            value = value.trim();
            if (value.length() < 10 || value.length() > 2000) throw new IllegalArgumentException("invalid reason");
        }
    }
    public static ManualOperationReason of(String value) { return new ManualOperationReason(value); }
}
