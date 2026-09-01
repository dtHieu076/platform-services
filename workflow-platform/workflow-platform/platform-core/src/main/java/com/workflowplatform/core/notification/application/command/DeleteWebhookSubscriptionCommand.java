package com.workflowplatform.core.notification.application.command;

import java.util.UUID;

public record DeleteWebhookSubscriptionCommand(String environment, UUID webhookSubscriptionId) {
}
