package com.workflowplatform.core.dashboard.domain.valueobject;

public record FailureCount(Long value) {
    public FailureCount {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("FAILURE_COUNT_NEGATIVE");
        }
    }
    public static FailureCount of(Long value) { return new FailureCount(value == null ? 0L : value); }
}
