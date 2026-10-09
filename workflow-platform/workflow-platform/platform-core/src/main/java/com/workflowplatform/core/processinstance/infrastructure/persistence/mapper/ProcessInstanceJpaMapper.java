package com.workflowplatform.core.processinstance.infrastructure.persistence.mapper;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceJpaEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceJpaMapper {
  public ProcessInstance toDomain(ProcessInstanceJpaEntity e) {
    return ProcessInstance.reconstitute(e.getId(), e.getEnvironmentId(), e.getProcessDefinitionId(), e.getProcessVersion(), e.getProcessKey(), e.getBusinessKey(), e.getZeebeProcessInstanceKey(), e.getStatus(), e.getStartedByType(), e.getStartedByUserId(), e.getStartedByServiceId(), e.getStartTime(), e.getEndTime(), e.getTerminateReason(), e.getVariables());
  }
  public ProcessInstanceJpaEntity toEntity(ProcessInstance d) {
    var e = new ProcessInstanceJpaEntity();
    e.setId(d.id().value()); e.setEnvironmentId(d.environmentId().value()); e.setProcessDefinitionId(d.processDefinitionId().value()); e.setProcessVersion(d.processDefinitionVersion().value()); e.setProcessKey(d.processKey().value()); e.setBusinessKey(d.businessKey()==null?null:d.businessKey().value()); e.setZeebeProcessInstanceKey(d.zeebeProcessInstanceKey().value()); e.setStatus(d.status().name().toLowerCase()); e.setStartedByType(d.startedByType().name().toLowerCase()); e.setStartedByUserId(d.startedByUserId()); e.setStartedByServiceId(d.startedByServiceId()); e.setStartTime(d.startTime()); e.setEndTime(d.endTime()); e.setTerminateReason(d.terminateReason()); e.setVariables(d.variables());
    return e;
  }
}
