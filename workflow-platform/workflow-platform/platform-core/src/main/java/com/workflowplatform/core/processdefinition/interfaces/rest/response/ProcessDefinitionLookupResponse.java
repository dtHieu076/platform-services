package com.workflowplatform.core.processdefinition.interfaces.rest.response;

public record ProcessDefinitionLookupResponse(java.util.UUID processDefinitionId, String processKey, String processName, int latestVersion, String ownerTeamName) {}
