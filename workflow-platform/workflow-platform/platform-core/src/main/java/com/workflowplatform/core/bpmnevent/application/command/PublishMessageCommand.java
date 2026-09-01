package com.workflowplatform.core.bpmnevent.application.command;

import java.time.Duration;
import java.util.Map;

public record PublishMessageCommand(
        String environment,
        String name,
        String correlationKey,
        String messageId,
        Duration timeToLive,
        Map<String, Object> variables) {
    public PublishMessageCommand {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}
