package com.workflowplatform.core.processinstance.infrastructure.persistence.mapper;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import com.workflowplatform.core.processinstance.domain.valueobject.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceElementJpaEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProcessInstanceElementJpaMapper {

  public ProcessInstanceElement toDomain(ProcessInstanceElementJpaEntity e) {
    if (e == null) return null;
    return new ProcessInstanceElement(
        e.getId(),
        ProcessInstanceId.of(e.getProcessInstanceId()),
        ElementInstanceKey.of(e.getElementInstanceKey()),
        ElementId.of(e.getElementId()),
        ElementName.of(e.getElementName()),
        ElementType.of(e.getElementType()),
        e.getState(),
        e.getActivatedAt(),
        e.getCompletedAt(),
        e.getPosition());
  }

  public ProcessInstanceElementJpaEntity toEntity(ProcessInstanceElement d) {
    if (d == null) return null;
    var e = new ProcessInstanceElementJpaEntity();
    e.setId(d.id());
    e.setProcessInstanceId(d.processInstanceId().value());
    e.setElementInstanceKey(d.elementInstanceKey().value());
    e.setElementId(d.elementId().value());
    e.setElementName(d.elementName() == null ? null : d.elementName().value());
    e.setElementType(d.elementType() == null ? null : d.elementType().value());
    e.setState(d.state());
    e.setActivatedAt(d.activatedAt());
    e.setCompletedAt(d.completedAt());
    e.setPosition(d.position());
    return e;
  }
}
