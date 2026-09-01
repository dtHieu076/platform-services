package com.workflowplatform.core.notification.interfaces.rest.request;

import java.util.List;
import java.util.UUID;

public record CreateWebhookSubscriptionRequest(String targetUrl, List<String> eventTypes, String description, UUID scopeProcessDefinitionId) {
}
