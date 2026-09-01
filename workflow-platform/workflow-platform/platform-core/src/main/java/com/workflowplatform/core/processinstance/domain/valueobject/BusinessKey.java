package com.workflowplatform.core.processinstance.domain.valueobject;

public record BusinessKey(String value) {
    public BusinessKey {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("invalid businessKey");
            }
        }
    }

    public static BusinessKey of(String value) {
        return new BusinessKey(value);
    }
}