package com.workflowplatform.core.shared.application.workflowengine.model;

import java.util.Objects;

public record WorkflowInstanceReference(String value) {
    public WorkflowInstanceReference {
        Objects.requireNonNull(value, "value");
        value = value.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("value must not be blank");
        }
    }
}
