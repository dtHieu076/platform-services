package com.workflowplatform.core.incident.application.query;

public record LookupIncidentsQuery(java.util.UUID environmentId, String search, int limit) {}
