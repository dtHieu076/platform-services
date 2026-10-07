package com.workflowplatform.core.processinstance.domain.model;

import com.workflowplatform.core.processinstance.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceElement(
    UUID id,
    ProcessInstanceId processInstanceId,
    ElementInstanceKey elementInstanceKey,
    ElementId elementId,
    ElementName elementName,
    ElementType elementType,
    String state,
    Instant activatedAt,
    Instant completedAt,
    long position) {

  public static ProcessInstanceElement create(
      UUID processInstanceId,
      Long elementInstanceKey,
      String elementId,
      String elementName,
      String elementType,
      String state,
      Instant activatedAt,
      Instant completedAt,
      long position) {
    return new ProcessInstanceElement(
        UUID.randomUUID(),
        ProcessInstanceId.of(processInstanceId),
        ElementInstanceKey.of(elementInstanceKey),
        ElementId.of(elementId),
        ElementName.of(elementName),
        ElementType.of(elementType),
        state,
        activatedAt,
        completedAt,
        position);
  }
}
