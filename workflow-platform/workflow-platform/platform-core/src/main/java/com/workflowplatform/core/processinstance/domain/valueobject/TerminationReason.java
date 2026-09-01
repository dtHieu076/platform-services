package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record TerminationReason(String value) {
    public TerminationReason {
        Objects.requireNonNull(value, "reason");
        if (value != null) {
            value = value.trim();
            if (value.length() < 10 || value.length() > 2000) throw new IllegalArgumentException("invalid reason");
        }
    }
    public static TerminationReason of(String value) { return new TerminationReason(value); }
}
