package com.workflowplatform.core.processinstance.pipeline;

import java.time.Instant;
import java.util.UUID;

public record ElementInstanceState(
    long elementInstanceKey,
    long zeebeProcessInstanceKey,
    UUID processInstanceId,
    String elementId,
    String elementName,
    String elementType,
    String status,
    Instant startedAt,
    Instant endedAt,
    long lastPosition) {

  public static ElementInstanceState initial(
      long elementKey,
      long piKey,
      UUID piId,
      String elementId,
      String name,
      String type,
      Instant at,
      long pos) {
    return new ElementInstanceState(
        elementKey, piKey, piId, elementId, name, type, "active", at, null, pos);
  }

  public ElementInstanceState withStatus(String s, Instant at, long pos) {
    return new ElementInstanceState(
        elementInstanceKey,
        zeebeProcessInstanceKey,
        processInstanceId,
        elementId,
        elementName,
        elementType,
        s,
        startedAt,
        at,
        pos);
  }
}
