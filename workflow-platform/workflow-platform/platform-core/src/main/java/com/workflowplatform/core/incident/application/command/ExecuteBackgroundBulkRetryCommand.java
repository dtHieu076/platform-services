package com.workflowplatform.core.incident.application.command;

public record ExecuteBackgroundBulkRetryCommand(java.util.UUID environmentId, java.util.Map<String,Object> filters, java.util.List<java.util.UUID> scopeTeamIds, String note) {}
