package com.workflowplatform.core.processdefinition.interfaces.rest.request;

public record MigrateProcessDefinitionRequest(int targetVersion, boolean confirmed, String reason) {}
