package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;

public record ProcessInstanceElementResponse(
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String elementType,
    String state,
    Instant enteredAt,
    Instant exitedAt) {}
