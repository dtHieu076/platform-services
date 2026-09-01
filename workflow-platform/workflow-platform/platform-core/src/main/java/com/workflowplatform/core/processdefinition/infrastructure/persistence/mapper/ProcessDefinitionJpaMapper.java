package com.workflowplatform.core.processdefinition.infrastructure.persistence.mapper;

import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;

public final class ProcessDefinitionJpaMapper {
    public ProcessDefinition toDomain(ProcessDefinitionJpaEntity e) {
        return ProcessDefinition.reconstitute(e.getId(), e.getEnvironmentId(), e.getBpmnProcessId(), e.getName(), e.getDescription(), e.getOwnerTeamId(), e.getStatus(), e.getLatestVersion(), e.getCreatedBy(), e.getArchivedAt(), e.getArchivedBy(), e.getArchivedReason(), e.getCreatedAt(), e.getUpdatedAt());
    }
    public ProcessDefinitionJpaEntity toEntity(ProcessDefinition d) {
        var e = new ProcessDefinitionJpaEntity();
        e.setId(d.id().value()); e.setEnvironmentId(d.environmentId().value()); e.setBpmnProcessId(d.bpmnProcessId().value()); e.setName(d.name().value()); e.setDescription(d.description().value()); e.setOwnerTeamId(d.ownerTeamId()==null?null:d.ownerTeamId().value()); e.setStatus(d.status().name().toLowerCase()); e.setLatestVersion(d.latestVersion().value()); e.setCreatedBy(d.createdBy()); e.setArchivedAt(d.archivedAt()); e.setArchivedBy(d.archivedBy()); e.setArchivedReason(d.archivedReason()); e.setCreatedAt(d.createdAt()); e.setUpdatedAt(d.updatedAt());
        return e;
    }
}
