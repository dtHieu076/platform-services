package com.workflowplatform.core.topic.domain.valueobject;

public record RetryBackoffMillis(Long value) {
    public RetryBackoffMillis {
        if (value == null) {
            value = 1000L;
        }
        if (value < 0 || value > 86_400_000L) {
            throw new IllegalArgumentException("TOPIC_RETRY_BACKOFF_OUT_OF_RANGE");
        }
    }
    public static RetryBackoffMillis of(Long value) { return new RetryBackoffMillis(value); }
}
