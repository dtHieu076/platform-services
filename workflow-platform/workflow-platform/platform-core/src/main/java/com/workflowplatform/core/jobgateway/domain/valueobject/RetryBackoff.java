package com.workflowplatform.core.jobgateway.domain.valueobject;

public record RetryBackoff(Long millis) {
    public RetryBackoff {
        if (millis != null && millis < 0) {
            throw new IllegalArgumentException("retryBackoff must not be negative");
        }
    }

    public static RetryBackoff of(Long millis) {
        return new RetryBackoff(millis);
    }
}
