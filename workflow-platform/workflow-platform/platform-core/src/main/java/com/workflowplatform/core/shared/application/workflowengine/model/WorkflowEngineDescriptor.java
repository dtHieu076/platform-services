package com.workflowplatform.core.shared.application.workflowengine.model;

import java.util.Objects;

public record WorkflowEngineDescriptor(
        WorkflowEngineId id,
        String displayName,
        String adapterVersion) {

    public WorkflowEngineDescriptor {
        Objects.requireNonNull(id, "id");
        displayName = requireText(displayName, "displayName");
        adapterVersion = requireText(adapterVersion, "adapterVersion");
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
