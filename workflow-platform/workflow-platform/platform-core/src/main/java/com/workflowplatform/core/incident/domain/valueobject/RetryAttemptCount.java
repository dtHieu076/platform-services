package com.workflowplatform.core.incident.domain.valueobject;

public record RetryAttemptCount(int value) {
    public RetryAttemptCount { if (value < 0) throw new IllegalArgumentException("retryAttempts must be non-negative"); }
    public static RetryAttemptCount of(Integer value) { return new RetryAttemptCount(value == null ? 0 : value); }
    public RetryAttemptCount increment() { return new RetryAttemptCount(value + 1); }
}
