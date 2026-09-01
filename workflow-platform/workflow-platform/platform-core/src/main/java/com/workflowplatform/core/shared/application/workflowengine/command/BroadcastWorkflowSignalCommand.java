package com.workflowplatform.core.shared.application.workflowengine.command;

import java.util.Map;
import java.util.Objects;

public record BroadcastWorkflowSignalCommand(String name, Map<String, Object> variables) {
    public BroadcastWorkflowSignalCommand {
        Objects.requireNonNull(name, "name");
        name = name.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
