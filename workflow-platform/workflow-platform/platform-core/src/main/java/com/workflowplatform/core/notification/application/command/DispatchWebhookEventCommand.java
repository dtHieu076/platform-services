package com.workflowplatform.core.notification.application.command;

import java.util.Map;
import java.util.UUID;

public record DispatchWebhookEventCommand(UUID environmentId, String eventType, Map<String, Object> payload) {
    public DispatchWebhookEventCommand {
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
