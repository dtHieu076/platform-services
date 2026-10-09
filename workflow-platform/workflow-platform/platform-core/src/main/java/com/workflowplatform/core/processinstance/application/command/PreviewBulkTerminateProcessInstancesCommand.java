package com.workflowplatform.core.processinstance.application.command;

public record PreviewBulkTerminateProcessInstancesCommand(
    java.util.UUID environmentId,
    java.util.List<String> statuses,
    java.util.UUID processDefinitionId,
    String processKey,
    String businessKey,
    java.util.UUID startedByServiceId,
    java.time.Instant startedAfter,
    java.time.Instant startedBefore,
    Boolean hasIncident) {}
