package com.workflowplatform.core.dashboard.domain.valueobject;

public record SuccessCount(Long value) {
    public SuccessCount {
        if (value != null && value < 0) {
            throw new IllegalArgumentException("SUCCESS_COUNT_NEGATIVE");
        }
    }
    public static SuccessCount of(Long value) { return new SuccessCount(value == null ? 0L : value); }
}
