package com.workflowplatform.core.processdefinition.domain.model;

import com.workflowplatform.core.processdefinition.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record ProcessDefinitionVersion(
    ProcessDefinitionVersionId id,
    ProcessDefinitionId processDefinitionId,
    VersionNumber versionNumber,
    ZeebeDeploymentKey zeebeDeploymentKey,
    ZeebeProcessDefinitionKey zeebeProcessDefinitionKey,
    BpmnContent bpmnContent,
    BpmnHash bpmnHash,
    DeploySource deploySource,
    MigrationPolicy migrationPolicy,
    UUID deployedBy,
    Instant deployedAt,
    ChangeSummary changeSummary
) {
    public static ProcessDefinitionVersion createNew(UUID processDefinitionId, int versionNumber, Long zeebeDeploymentKey, Long zeebeProcessDefinitionKey, String bpmnContent, String bpmnHash, String deploySource, String migrationPolicy, UUID deployedBy, Instant now, String changeSummary) {
        return new ProcessDefinitionVersion(ProcessDefinitionVersionId.of(UUID.randomUUID()), ProcessDefinitionId.of(processDefinitionId), VersionNumber.of(versionNumber), ZeebeDeploymentKey.of(zeebeDeploymentKey), ZeebeProcessDefinitionKey.of(zeebeProcessDefinitionKey), BpmnContent.of(bpmnContent), BpmnHash.of(bpmnHash), DeploySource.from(deploySource), MigrationPolicy.from(migrationPolicy), deployedBy, now, ChangeSummary.of(changeSummary));
    }
}
