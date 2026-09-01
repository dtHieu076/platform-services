package com.workflowplatform.core.processdefinition.application.view;

public record ProcessDefinitionLookupView(java.util.UUID processDefinitionId, String processKey, String processName, int latestVersion, String ownerTeamName) {}
