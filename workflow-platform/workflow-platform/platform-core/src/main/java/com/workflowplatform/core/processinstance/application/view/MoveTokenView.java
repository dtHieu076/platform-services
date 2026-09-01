package com.workflowplatform.core.processinstance.application.view;

public record MoveTokenView(Long fromElementInstanceKey, String fromElementId, String toElementId, java.time.Instant movedAt) {}
