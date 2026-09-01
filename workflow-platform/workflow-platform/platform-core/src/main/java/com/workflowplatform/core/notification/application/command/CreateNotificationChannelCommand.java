package com.workflowplatform.core.notification.application.command;

import java.util.Map;

public record CreateNotificationChannelCommand(String environment, String name, String type, Map<String, Object> config) {
    public CreateNotificationChannelCommand {
        config = config == null ? Map.of() : Map.copyOf(config);
    }
}
