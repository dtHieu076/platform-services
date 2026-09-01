package com.workflowplatform.core.bpmnevent.domain.valueobject;

public record CorrelationKey(String value) {
    public CorrelationKey {
        if (value != null) {
            value = value.trim();
            if (value.length() > 1024) {
                throw new IllegalArgumentException("correlationKey too long");
            }
        }
    }

    public static CorrelationKey of(String value) {
        return new CorrelationKey(value);
    }
}
