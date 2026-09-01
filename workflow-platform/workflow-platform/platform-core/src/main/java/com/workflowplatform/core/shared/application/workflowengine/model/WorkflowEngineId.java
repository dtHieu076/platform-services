package com.workflowplatform.core.shared.application.workflowengine.model;

import java.util.Objects;

public record WorkflowEngineId(String value) {
    public WorkflowEngineId {
        value = requireText(value, "value");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return normalized;
    }
}
