package com.workflowplatform.core.incident.infrastructure.persistence.mapper;

import com.workflowplatform.core.incident.domain.model.Incident;
import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class IncidentJpaMapper {

  public Incident toDomain(IncidentJpaEntity e) {
    return Incident.reconstitute(
        e.getId(),
        e.getZeebeIncidentKey(),
        e.getProcessInstanceId(),
        e.getProcessDefinitionId(),
        e.getTopicId(),
        e.getJobId(),
        e.getZeebeJobKey(),
        e.getElementInstanceKey(),
        e.getElementId(),
        e.getIncidentType(),
        e.getIncidentMessage(),
        e.getStatus(),
        e.getRetryAttempts(),
        e.getLastRetryAt(),
        e.getResolvedAt(),
        e.getResolvedBy(),
        e.getResolutionNote(),
        e.getCreatedAt());
  }

  public IncidentJpaEntity toEntity(Incident d) {
    var e = new IncidentJpaEntity();
    e.setId(d.id().value());
    e.setZeebeIncidentKey(d.zeebeIncidentKey() == null ? null : d.zeebeIncidentKey().value());
    e.setProcessInstanceId(d.processInstanceId().value());
    e.setProcessDefinitionId(
        d.processDefinitionId() == null ? null : d.processDefinitionId().value());
    e.setTopicId(d.topicId() == null ? null : d.topicId().value());
    e.setJobId(d.jobId() == null ? null : d.jobId().value());
    e.setZeebeJobKey(d.zeebeJobKey() == null ? null : d.zeebeJobKey().value());
    e.setElementInstanceKey(d.elementInstanceKey() == null ? null : d.elementInstanceKey().value());
    e.setElementId(d.elementId() == null ? null : d.elementId().value());
    e.setIncidentType(d.incidentType() == null ? null : d.incidentType().value());
    e.setIncidentMessage(d.incidentMessage() == null ? null : d.incidentMessage().value());
    e.setStatus(d.status().name().toLowerCase());
    e.setRetryAttempts(d.retryAttempts().value());
    e.setLastRetryAt(d.lastRetryAt());
    e.setResolvedAt(d.resolvedAt());
    e.setResolvedBy(d.resolvedBy());
    e.setResolutionNote(d.resolutionNote());
    e.setCreatedAt(d.createdAt());
    return e;
  }
}
