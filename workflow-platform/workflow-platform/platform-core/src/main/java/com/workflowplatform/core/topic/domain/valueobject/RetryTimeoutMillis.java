package com.workflowplatform.core.topic.domain.valueobject;

public record RetryTimeoutMillis(Long value) {
    public RetryTimeoutMillis {
        if (value == null) {
            value = 30_000L;
        }
        if (value <= 0 || value > 86_400_000L) {
            throw new IllegalArgumentException("TOPIC_RETRY_TIMEOUT_OUT_OF_RANGE");
        }
    }
    public static RetryTimeoutMillis of(Long value) { return new RetryTimeoutMillis(value); }
}
