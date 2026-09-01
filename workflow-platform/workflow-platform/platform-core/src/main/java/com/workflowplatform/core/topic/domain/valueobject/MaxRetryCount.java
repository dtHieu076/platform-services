package com.workflowplatform.core.topic.domain.valueobject;

public record MaxRetryCount(Integer value) {
    public MaxRetryCount {
        if (value == null) {
            value = 3;
        }
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException("TOPIC_MAX_RETRY_COUNT_OUT_OF_RANGE");
        }
    }
    public static MaxRetryCount of(Integer value) { return new MaxRetryCount(value); }
}
