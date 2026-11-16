package com.workflowplatform.core.selfhealing.integration.notification;

import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebhookAdapter implements NotificationPort {
  private static final String SCHEMA_VERSION = "1.0";
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  @Override
  public void dispatch(UUID environmentId, String eventType, Map<String, Object> payload) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    if (eventType == null || eventType.isBlank()) {
      throw new IllegalArgumentException("eventType is required");
    }
    String normalizedEventType = eventType.trim();
    Instant occurredAt = Instant.now();
    Map<String, Object> normalizedPayload = normalizePayload(payload);
    UUID aggregateId = resolveAggregateId(normalizedPayload);
    String correlationKey = resolveCorrelationKey(normalizedPayload, aggregateId);
    UUID sourceEventId =
        createSourceEventId(
            environmentId, normalizedEventType, normalizedPayload, aggregateId, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            normalizedEventType,
            SCHEMA_VERSION,
            aggregateId,
            resolveUuid(normalizedPayload, "processDefinitionId"),
            resolveUuid(normalizedPayload, "teamId"),
            correlationKey,
            normalizedPayload,
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "selfhealing_notification_dispatch_failed env={} type={} sourceEventId={} error={}",
          environmentId,
          normalizedEventType,
          sourceEventId,
          exception.getMessage());
    }
  }

  private Map<String, Object> normalizePayload(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return Map.of();
    }
    Map<String, Object> normalized = new LinkedHashMap<>();
    payload.forEach((key, value) -> {
      if (key == null || key.isBlank() || value == null) {
        return;
      }
      normalized.put(key.trim(), normalizeValue(value));
    });
    return Map.copyOf(normalized);
  }

  private Object normalizeValue(Object value) {
    if (value instanceof UUID uuid) {
      return uuid.toString();
    }
    if (value instanceof Enum<?> enumValue) {
      return enumValue.name();
    }
    return value;
  }

  private UUID resolveAggregateId(Map<String, Object> payload) {
    UUID failureId = resolveUuid(payload, "failureId");
    if (failureId != null) {
      return failureId;
    }
    UUID processInstanceId = resolveUuid(payload, "processInstanceId");
    if (processInstanceId != null) {
      return processInstanceId;
    }
    UUID incidentId = resolveUuid(payload, "incidentId");
    if (incidentId != null) {
      return incidentId;
    }
    UUID serviceId = resolveUuid(payload, "serviceId");
    if (serviceId != null) {
      return serviceId;
    }
    return null;
  }

  private String resolveCorrelationKey(Map<String, Object> payload, UUID aggregateId) {
    String explicitCorrelationKey = resolveString(payload, "correlationKey");
    if (explicitCorrelationKey != null) {
      return explicitCorrelationKey;
    }
    if (aggregateId != null) {
      return aggregateId.toString();
    }
    String failureKey = resolveString(payload, "failureKey");
    if (failureKey != null) {
      return failureKey;
    }
    return null;
  }

  private UUID createSourceEventId(
      UUID environmentId,
      String eventType,
      Map<String, Object> payload,
      UUID aggregateId,
      Instant occurredAt) {
    String explicitEventId = resolveString(payload, "eventId");
    if (explicitEventId != null) {
      UUID parsedEventId = parseUuid(explicitEventId);
      if (parsedEventId != null) {
        return parsedEventId;
      }
      return UUID.nameUUIDFromBytes(
          ("selfhealing-event" + "|" + environmentId + "|" + eventType + "|" + explicitEventId)
              .getBytes(StandardCharsets.UTF_8));
    }
    String source =
        "selfhealing-notification"
            + "|"
            + environmentId
            + "|"
            + eventType
            + "|"
            + Objects.toString(aggregateId, "")
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private UUID resolveUuid(Map<String, Object> payload, String key) {
    Object value = payload.get(key);
    if (value instanceof UUID uuid) {
      return uuid;
    }
    if (value instanceof String text) {
      return parseUuid(text);
    }
    return null;
  }

  private UUID parseUuid(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return UUID.fromString(value.trim());
    } catch (IllegalArgumentException exception) {
      return null;
    }
  }

  private String resolveString(Map<String, Object> payload, String key) {
    Object value = payload.get(key);
    if (value == null) {
      return null;
    }
    String text = value.toString().trim();
    return text.isEmpty() ? null : text;
  }
}
