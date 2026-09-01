package com.workflowplatform.core.job.domain.valueobject;

public record ElementId(String value) {
    public ElementId {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("ELEMENT_ID_TOO_LONG");
            }
        }
    }

    public static ElementId of(String value) {
        return new ElementId(value);
    }
}
