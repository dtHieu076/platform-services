package com.workflowplatform.core.incident.application.command;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExecuteBackgroundBulkRetryCommand(
    UUID environmentId,
    Map<String, Object> filters,
    List<java.util.UUID> scopeTeamIds,
    String note) {}
