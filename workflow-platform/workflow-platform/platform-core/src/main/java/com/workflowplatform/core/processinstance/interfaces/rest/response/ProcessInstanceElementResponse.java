package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record ProcessInstanceElementResponse(Long elementInstanceKey, String elementId, String elementName, String elementType, String state, java.time.Instant activatedAt, java.time.Instant completedAt) {}
