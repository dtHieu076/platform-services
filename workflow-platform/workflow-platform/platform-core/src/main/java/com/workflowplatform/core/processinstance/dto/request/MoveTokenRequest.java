package com.workflowplatform.core.processinstance.dto.request;

public record MoveTokenRequest(
    Long fromElementInstanceKey,
    String fromElementId,
    String toElementId,
    Boolean cancelCurrentToken,
    String reason,
    Boolean confirm) {}
