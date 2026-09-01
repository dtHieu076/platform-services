package com.workflowplatform.core.processdefinition.application.query;

public record MigratePreflightQuery(java.util.UUID processDefinitionId, int targetVersion) {}
