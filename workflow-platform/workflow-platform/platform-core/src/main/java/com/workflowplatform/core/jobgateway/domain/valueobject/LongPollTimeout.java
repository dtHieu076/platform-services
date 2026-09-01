package com.workflowplatform.core.jobgateway.domain.valueobject;

public record LongPollTimeout(Long millis) {
    public LongPollTimeout {
        millis = millis == null ? 0L : millis;
        if (millis < 0) {
            throw new IllegalArgumentException("longPoll timeout must not be negative");
        }
    }

    public static LongPollTimeout of(Long millis) {
        return new LongPollTimeout(millis);
    }
}
