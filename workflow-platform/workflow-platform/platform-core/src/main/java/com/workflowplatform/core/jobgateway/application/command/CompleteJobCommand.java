package com.workflowplatform.core.jobgateway.application.command;

import java.util.Map;

public record CompleteJobCommand(
        String apiKey,
        String environment,
        Long jobKey,
        String workerId,
        Map<String, Object> variables) {
    public CompleteJobCommand {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
