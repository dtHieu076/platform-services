package com.workflowplatform.core.processinstance.application.view;

public record ProcessInstanceElementView(
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String elementType,
    String state,
    java.time.Instant enteredAt,
    java.time.Instant exitedAt) {}
