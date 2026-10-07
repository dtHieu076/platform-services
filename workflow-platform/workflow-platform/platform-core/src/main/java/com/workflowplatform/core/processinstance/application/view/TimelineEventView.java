package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record TimelineEventView(
    UUID id,
    UUID processInstanceId,
    Instant occurredAt,
    String eventType,
    String source,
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
    Map<String, Object> metadata) {}
