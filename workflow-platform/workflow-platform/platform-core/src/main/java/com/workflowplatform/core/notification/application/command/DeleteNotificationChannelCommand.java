package com.workflowplatform.core.notification.application.command;

import java.util.UUID;

public record DeleteNotificationChannelCommand(String environment, UUID notificationChannelId) {
}
