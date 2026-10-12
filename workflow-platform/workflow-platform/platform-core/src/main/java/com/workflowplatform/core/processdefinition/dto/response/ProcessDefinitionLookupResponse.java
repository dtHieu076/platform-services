package com.workflowplatform.core.processdefinition.dto.response;

import java.util.UUID;

public record ProcessDefinitionLookupResponse(
    UUID processDefinitionId,
    String processKey,
    String processName,
    int latestVersion,
    String ownerTeamName) {}
