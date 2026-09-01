package com.workflowplatform.core.shared.application.workflowengine.model;

import java.util.Objects;

public record WorkflowElementInstanceReference(String value) {
    public WorkflowElementInstanceReference {
        Objects.requireNonNull(value, "value");
        value = value.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("value must not be blank");
        }
    }
}
