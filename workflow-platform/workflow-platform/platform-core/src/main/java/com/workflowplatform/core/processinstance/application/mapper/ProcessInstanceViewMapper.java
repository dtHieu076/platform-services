package com.workflowplatform.core.processinstance.application.mapper;

import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceViewMapper {
  public ProcessInstanceView toView(ProcessInstance i) {
    return new ProcessInstanceView(
        i.id().value(),
        i.zeebeProcessInstanceKey().value(),
        i.processDefinitionId().value(),
        i.processKey().value(),
        i.processDefinitionVersion().value(),
        i.businessKey() == null ? null : i.businessKey().value(),
        i.status().name().toLowerCase(),
        i.startedByType().name().toLowerCase(),
        i.startTime(),
        i.endTime());
  }
}
