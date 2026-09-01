package com.workflowplatform.core.processinstance.application.query;

public record LookupProcessInstancesQuery(java.util.UUID environmentId, String search, int limit) {}
