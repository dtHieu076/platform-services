package com.workflowplatform.core.bpmnevent.domain.valueobject;

import java.util.Objects;

public record SignalName(String value) {
    public SignalName {
        Objects.requireNonNull(value, "signalName");
        value = value.trim();
        if (value.isBlank() || value.length() > 255) {
            throw new IllegalArgumentException("invalid signalName");
        }
    }

    public static SignalName of(String value) {
        return new SignalName(value);
    }
}
