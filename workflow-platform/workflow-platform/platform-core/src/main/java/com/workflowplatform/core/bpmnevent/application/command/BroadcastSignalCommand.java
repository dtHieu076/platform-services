package com.workflowplatform.core.bpmnevent.application.command;

import java.util.Map;

public record BroadcastSignalCommand(String environment, String name, Map<String, Object> variables) {
    public BroadcastSignalCommand {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
