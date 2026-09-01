package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ProcessInstanceVariableName(String value) {
    public ProcessInstanceVariableName {
        Objects.requireNonNull(value, "variableName");
        if (value != null) {
            value = value.trim();
            if (value.length() < 1 || value.length() > 255) throw new IllegalArgumentException("invalid variableName");
        }
    }
    public static ProcessInstanceVariableName of(String value) { return new ProcessInstanceVariableName(value); }
}
