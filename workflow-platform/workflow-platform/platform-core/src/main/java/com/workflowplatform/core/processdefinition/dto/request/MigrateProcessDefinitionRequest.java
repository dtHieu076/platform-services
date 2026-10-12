package com.workflowplatform.core.processdefinition.dto.request;

public record MigrateProcessDefinitionRequest(
    int targetVersion, boolean confirmed, String reason) {}
