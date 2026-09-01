package com.workflowplatform.core.processinstance.interfaces.rest.response;

public record MoveTokenResponse(Long fromElementInstanceKey, String fromElementId, String toElementId, java.time.Instant movedAt) {}
