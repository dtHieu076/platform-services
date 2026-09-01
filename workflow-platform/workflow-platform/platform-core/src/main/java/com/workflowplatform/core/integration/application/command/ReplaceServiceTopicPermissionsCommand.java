package com.workflowplatform.core.integration.application.command;

import java.util.Set;
import java.util.UUID;

public record ReplaceServiceTopicPermissionsCommand(
        String environment,
        UUID serviceId,
        Set<String> topicNames,
        String reason,
        UUID actorId) {
    public ReplaceServiceTopicPermissionsCommand {
        topicNames = topicNames == null ? Set.of() : Set.copyOf(topicNames);
    }
}
