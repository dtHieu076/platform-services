package com.workflowplatform.core.processinstance.application.command;

public record SyncProcessInstanceVariableRecordCommand(java.util.UUID processInstanceId, String variableName, Long scopeElementInstanceKey, java.util.Map<String,Object> value, java.time.Instant occurredAt) {}
