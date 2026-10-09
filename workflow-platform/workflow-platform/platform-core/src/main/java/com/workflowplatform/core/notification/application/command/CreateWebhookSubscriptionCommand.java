package com.workflowplatform.core.notification.application.command;

import java.util.List;
import java.util.UUID;

public record CreateWebhookSubscriptionCommand(
    String environment,
    String targetUrl,
    List<String> eventTypes,
    String description,
    UUID scopeProcessDefinitionId) {
  public CreateWebhookSubscriptionCommand {
    eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes);
  }
}
