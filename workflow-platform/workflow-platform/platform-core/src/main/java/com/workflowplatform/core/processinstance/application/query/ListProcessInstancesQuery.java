package com.workflowplatform.core.processinstance.application.query;

public record ListProcessInstancesQuery(java.util.UUID environmentId, int page, int pageSize, java.util.List<String> statuses, java.util.UUID processDefinitionId, String processKey, String businessKey, java.util.UUID startedByServiceId, java.time.Instant startedAfter, java.time.Instant startedBefore, Boolean hasIncident, String sortBy, String sortDir) {}
