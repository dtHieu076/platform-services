package com.workflowplatform.core.usertask.application.command;

import java.util.Map;
import java.util.UUID;

public record CompleteUserTaskCommand(String environment, UUID userTaskId, Map<String, Object> variables, String action, String reason) {
    public CompleteUserTaskCommand {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
