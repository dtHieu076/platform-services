package com.workflowplatform.core.processinstance.domain.valueobject;

public record ElementName(String value) {
    public ElementName {
        if (value != null) {
            value = value.trim();
            if (value.length() > 255) {
                throw new IllegalArgumentException("invalid elementName");
            }
        }
    }

    public static ElementName of(String value) {
        return new ElementName(value);
    }
}