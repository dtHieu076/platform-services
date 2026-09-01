package com.workflowplatform.core.processinstance.interfaces.rest.request;

public record BulkTerminateProcessInstanceRequest(java.util.List<String> statuses, java.util.UUID processDefinitionId, String processKey, String businessKey, java.util.UUID startedByServiceId, java.time.Instant startedAfter, java.time.Instant startedBefore, Boolean hasIncident, String reason, Boolean confirm, Boolean notifyActiveWorkers) {}
