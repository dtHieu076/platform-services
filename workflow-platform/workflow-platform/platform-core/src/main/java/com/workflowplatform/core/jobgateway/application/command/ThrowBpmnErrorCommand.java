package com.workflowplatform.core.jobgateway.application.command;

import java.util.Map;

public record ThrowBpmnErrorCommand(
        String apiKey,
        String environment,
        Long jobKey,
        String workerId,
        String errorCode,
        String errorMessage,
        Map<String, Object> variables) {
    public ThrowBpmnErrorCommand {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
