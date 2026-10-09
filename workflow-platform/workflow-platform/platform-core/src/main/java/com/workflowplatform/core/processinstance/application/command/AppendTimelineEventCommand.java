package com.workflowplatform.core.processinstance.application.command;

import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Builder;

@Builder
public record AppendTimelineEventCommand(
    UUID processInstanceId,
    UUID environmentId,
    Instant occurredAt,
    Long zeebePosition,
    TimelineEventType eventType,
    TimelineEventSource source,
    String actorType,
    UUID actorId,
    String workerInstanceId,
    UUID workerServiceId,
    String workerServiceName,
    String elementId,
    String elementName,
    Long elementInstanceKey,
    Long jobKey,
    String topicName,
    Map<String, Object> variablesReceived,
    Map<String, Object> variablesEmitted,
    String errorCode,
    String errorMessage,
    Integer durationMs,
    String correlationId,
    String requestId,
    Map<String, Object> metadata) {

  public AppendTimelineEventCommand {
    Objects.requireNonNull(processInstanceId, "processInstanceId required");
    Objects.requireNonNull(environmentId, "environmentId required");
    Objects.requireNonNull(occurredAt, "occurredAt required");
    Objects.requireNonNull(eventType, "eventType required");
    Objects.requireNonNull(source, "source required");
    variablesReceived = variablesReceived == null ? null : Map.copyOf(variablesReceived);
    variablesEmitted = variablesEmitted == null ? null : Map.copyOf(variablesEmitted);
    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  }
}
