package com.workflowplatform.core.processdefinition.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessDefinitionVersionResponse(
        int versionNumber,
        Long zeebeDeploymentKey,
        Long zeebeProcessDefinitionKey,
        String deploySource,
        UUID deployedBy,
        String deployedByName,
        Instant deployedAt,
        String changeSummary,
        String bpmnContent) {
}