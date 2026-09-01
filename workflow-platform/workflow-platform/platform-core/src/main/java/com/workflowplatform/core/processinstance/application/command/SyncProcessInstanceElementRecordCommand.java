package com.workflowplatform.core.processinstance.application.command;

public record SyncProcessInstanceElementRecordCommand(java.util.UUID processInstanceId, Long elementInstanceKey, String elementId, String elementName, String elementType, String lifecycleState, java.time.Instant occurredAt) {}
