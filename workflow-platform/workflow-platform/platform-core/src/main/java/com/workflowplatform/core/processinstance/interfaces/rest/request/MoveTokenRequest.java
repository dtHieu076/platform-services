package com.workflowplatform.core.processinstance.interfaces.rest.request;

public record MoveTokenRequest(Long fromElementInstanceKey, String fromElementId, String toElementId, Boolean cancelCurrentToken, String reason, Boolean confirm) {}
