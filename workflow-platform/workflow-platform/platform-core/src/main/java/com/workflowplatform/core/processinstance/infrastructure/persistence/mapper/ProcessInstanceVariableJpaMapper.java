package com.workflowplatform.core.processinstance.infrastructure.persistence.mapper;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import com.workflowplatform.core.processinstance.domain.valueobject.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceVariableJpaEntity;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceVariableJpaMapper {

  public ProcessInstanceVariable toDomain(ProcessInstanceVariableJpaEntity e) {
    if (e == null) return null;
    return new ProcessInstanceVariable(
        e.getId(),
        ProcessInstanceId.of(e.getProcessInstanceId()),
        ProcessInstanceVariableName.of(e.getVariableName()),
        e.getScopeElementInstanceKey() == null
            ? null
            : ElementInstanceKey.of(e.getScopeElementInstanceKey()),
        e.getValue() == null ? Map.of() : e.getValue(),
        e.getUpdatedAt(),
        e.getPosition());
  }

  public ProcessInstanceVariableJpaEntity toEntity(ProcessInstanceVariable d) {
    if (d == null) return null;
    var e = new ProcessInstanceVariableJpaEntity();
    e.setId(d.id());
    e.setProcessInstanceId(d.processInstanceId().value());
    e.setVariableName(d.name().value());
    e.setScopeElementInstanceKey(
        d.scopeElementInstanceKey() == null ? null : d.scopeElementInstanceKey().value());
    e.setValue(d.value());
    e.setUpdatedAt(d.updatedAt());
    e.setPosition(d.position());
    return e;
  }
}
