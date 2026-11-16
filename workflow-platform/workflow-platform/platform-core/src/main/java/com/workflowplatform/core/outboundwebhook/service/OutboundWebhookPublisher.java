package com.workflowplatform.core.outboundwebhook.service;

import java.time.*;
import java.util.*;

public interface OutboundWebhookPublisher {
  void publish(OutboundWebhookMessage message);

  record OutboundWebhookMessage(
      UUID sourceEventId,
      UUID environmentId,
      String eventType,
      String schemaVersion,
      UUID aggregateId,
      UUID processDefinitionId,
      UUID teamId,
      String correlationKey,
      Map<String, Object> data,
      Instant occurredAt) {
    public OutboundWebhookMessage {
      sourceEventId = sourceEventId == null ? UUID.randomUUID() : sourceEventId;
      schemaVersion = schemaVersion == null ? "1.0" : schemaVersion;
      data = data == null ? Map.of() : Map.copyOf(data);
      occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
  }
}
