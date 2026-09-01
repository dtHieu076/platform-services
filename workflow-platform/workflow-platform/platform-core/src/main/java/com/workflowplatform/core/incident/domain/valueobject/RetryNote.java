package com.workflowplatform.core.incident.domain.valueobject;

public record RetryNote(String value) {
    public RetryNote {
        if (value != null) {
            value = value.trim();
            if (value.length() > 2000) {
                throw new IllegalArgumentException("invalid retryNote");
            }
        }
    }

    public static RetryNote of(String value) {
        return new RetryNote(value);
    }
}