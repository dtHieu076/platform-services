package com.workflowplatform.core.shared.application.workflowengine.command;

import java.util.Map;
import java.util.Objects;

public record StartWorkflowCommand(
        String processId,
        Integer version,
        String businessKey,
        Map<String, Object> variables) {

    public StartWorkflowCommand {
        Objects.requireNonNull(processId, "processId");
        processId = processId.trim();
        if (processId.isEmpty()) {
            throw new IllegalArgumentException("processId must not be blank");
        }
        if (version != null && version <= 0) {
            throw new IllegalArgumentException("version must be positive");
        }
        businessKey = normalizeNullable(businessKey);
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
