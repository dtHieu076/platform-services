package com.workflowplatform.core.processinstance.application.command;

import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Command bất biến ghi một sự kiện timeline. Dùng Builder vì có nhiều trường tùy chọn. */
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

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private UUID processInstanceId;
    private UUID environmentId;
    private Instant occurredAt;
    private Long zeebePosition;
    private TimelineEventType eventType;
    private TimelineEventSource source;
    private String actorType;
    private UUID actorId;
    private String workerInstanceId;
    private UUID workerServiceId;
    private String workerServiceName;
    private String elementId;
    private String elementName;
    private Long elementInstanceKey;
    private Long jobKey;
    private String topicName;
    private Map<String, Object> variablesReceived;
    private Map<String, Object> variablesEmitted;
    private String errorCode;
    private String errorMessage;
    private Integer durationMs;
    private String correlationId;
    private String requestId;
    private Map<String, Object> metadata;

    public Builder processInstanceId(UUID v) {
      this.processInstanceId = v;
      return this;
    }

    public Builder environmentId(UUID v) {
      this.environmentId = v;
      return this;
    }

    public Builder occurredAt(Instant v) {
      this.occurredAt = v;
      return this;
    }

    public Builder zeebePosition(Long v) {
      this.zeebePosition = v;
      return this;
    }

    public Builder eventType(TimelineEventType v) {
      this.eventType = v;
      return this;
    }

    public Builder source(TimelineEventSource v) {
      this.source = v;
      return this;
    }

    public Builder actorType(String v) {
      this.actorType = v;
      return this;
    }

    public Builder actorId(UUID v) {
      this.actorId = v;
      return this;
    }

    public Builder workerInstanceId(String v) {
      this.workerInstanceId = v;
      return this;
    }

    public Builder workerServiceId(UUID v) {
      this.workerServiceId = v;
      return this;
    }

    public Builder workerServiceName(String v) {
      this.workerServiceName = v;
      return this;
    }

    public Builder elementId(String v) {
      this.elementId = v;
      return this;
    }

    public Builder elementName(String v) {
      this.elementName = v;
      return this;
    }

    public Builder elementInstanceKey(Long v) {
      this.elementInstanceKey = v;
      return this;
    }

    public Builder jobKey(Long v) {
      this.jobKey = v;
      return this;
    }

    public Builder topicName(String v) {
      this.topicName = v;
      return this;
    }

    public Builder variablesReceived(Map<String, Object> v) {
      this.variablesReceived = v;
      return this;
    }

    public Builder variablesEmitted(Map<String, Object> v) {
      this.variablesEmitted = v;
      return this;
    }

    public Builder errorCode(String v) {
      this.errorCode = v;
      return this;
    }

    public Builder errorMessage(String v) {
      this.errorMessage = v;
      return this;
    }

    public Builder durationMs(Integer v) {
      this.durationMs = v;
      return this;
    }

    public Builder correlationId(String v) {
      this.correlationId = v;
      return this;
    }

    public Builder requestId(String v) {
      this.requestId = v;
      return this;
    }

    public Builder metadata(Map<String, Object> v) {
      this.metadata = v;
      return this;
    }

    public AppendTimelineEventCommand build() {
      return new AppendTimelineEventCommand(
          processInstanceId,
          environmentId,
          occurredAt,
          zeebePosition,
          eventType,
          source,
          actorType,
          actorId,
          workerInstanceId,
          workerServiceId,
          workerServiceName,
          elementId,
          elementName,
          elementInstanceKey,
          jobKey,
          topicName,
          variablesReceived,
          variablesEmitted,
          errorCode,
          errorMessage,
          durationMs,
          correlationId,
          requestId,
          metadata);
    }
  }
}
