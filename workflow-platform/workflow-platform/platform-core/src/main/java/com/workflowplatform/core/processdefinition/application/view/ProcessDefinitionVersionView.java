package com.workflowplatform.core.processdefinition.application.view;

import java.time.Instant;
import java.util.UUID;

public record ProcessDefinitionVersionView(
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