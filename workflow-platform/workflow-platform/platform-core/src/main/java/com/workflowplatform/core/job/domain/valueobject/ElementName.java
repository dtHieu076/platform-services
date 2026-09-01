package com.workflowplatform.core.job.domain.valueobject;

public record ElementName(String value) {
    public ElementName {
        if (value != null) {
            value = value.trim();
            if (value.length() > 500) {
                throw new IllegalArgumentException("ELEMENT_NAME_TOO_LONG");
            }
        }
    }

    public static ElementName of(String value) {
        return new ElementName(value);
    }
}
