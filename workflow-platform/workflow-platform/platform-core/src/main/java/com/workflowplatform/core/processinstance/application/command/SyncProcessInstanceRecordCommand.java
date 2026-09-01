package com.workflowplatform.core.processinstance.application.command;

public record SyncProcessInstanceRecordCommand(java.util.UUID environmentId, Long zeebeProcessInstanceKey, java.util.UUID processDefinitionId, int processVersion, String processKey, String businessKey, String lifecycleState, java.time.Instant occurredAt) {}
