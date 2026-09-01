package com.workflowplatform.core.bpmnevent.domain.valueobject;

import java.util.Objects;

public record MessageName(String value) {
    public MessageName {
        Objects.requireNonNull(value, "messageName");
        value = value.trim();
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("invalid messageName");
        }
    }

    public static MessageName of(String value) {
        return new MessageName(value);
    }
}
