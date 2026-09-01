package com.workflowplatform.core.shared.application.workflowengine.command;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

public record PublishWorkflowMessageCommand(
        String name,
        String correlationKey,
        String messageId,
        Map<String, Object> variables,
        Duration timeToLive) {

    public PublishWorkflowMessageCommand {
        name = requireText(name, "name");
        correlationKey = requireText(correlationKey, "correlationKey");
        messageId = normalizeNullable(messageId);
        variables = variables == null ? Map.of() : Map.copyOf(variables);
        if (timeToLive != null && timeToLive.isNegative()) {
            throw new IllegalArgumentException("timeToLive must not be negative");
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return normalized;
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
