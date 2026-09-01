package com.workflowplatform.core.processdefinition.application.query;

public record LookupProcessDefinitionsQuery(java.util.UUID environmentId, java.util.Set<java.util.UUID> scopeTeamIds, String search, int limit) {}
