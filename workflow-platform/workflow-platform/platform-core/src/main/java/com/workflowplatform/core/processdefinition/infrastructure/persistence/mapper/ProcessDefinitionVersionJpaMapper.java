package com.workflowplatform.core.processdefinition.infrastructure.persistence.mapper;

import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;
import com.workflowplatform.core.processdefinition.domain.valueobject.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionVersionJpaEntity;
import java.util.UUID;

public final class ProcessDefinitionVersionJpaMapper {
    public ProcessDefinitionVersion toDomain(ProcessDefinitionVersionJpaEntity e) {
        return new ProcessDefinitionVersion(ProcessDefinitionVersionId.of(e.getId()), ProcessDefinitionId.of(e.getProcessDefinitionId()), VersionNumber.of(e.getVersionNumber()), ZeebeDeploymentKey.of(e.getZeebeDeploymentKey()), ZeebeProcessDefinitionKey.of(e.getZeebeProcessDefinitionKey()), BpmnContent.of(e.getBpmnContent()), BpmnHash.of(e.getBpmnHash()), DeploySource.from(e.getDeploySource()), MigrationPolicy.from(e.getMigrationPolicy()), e.getDeployedBy(), e.getDeployedAt(), ChangeSummary.of(e.getChangeSummary()));
    }
    public ProcessDefinitionVersionJpaEntity toEntity(ProcessDefinitionVersion d) {
        var e = new ProcessDefinitionVersionJpaEntity();
        e.setId(d.id().value()); e.setProcessDefinitionId(d.processDefinitionId().value()); e.setVersionNumber(d.versionNumber().value()); e.setZeebeDeploymentKey(d.zeebeDeploymentKey().value()); e.setZeebeProcessDefinitionKey(d.zeebeProcessDefinitionKey().value()); e.setBpmnContent(d.bpmnContent().value()); e.setBpmnHash(d.bpmnHash().value()); e.setDeploySource(d.deploySource().name().toLowerCase()); e.setMigrationPolicy(d.migrationPolicy().name().toLowerCase()); e.setDeployedBy(d.deployedBy()); e.setDeployedAt(d.deployedAt()); e.setChangeSummary(d.changeSummary()==null?null:d.changeSummary().value());
        return e;
    }
}
