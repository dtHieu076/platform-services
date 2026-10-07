package com.workflowplatform.core.processinstance.interfaces.rest.mapper;

import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.interfaces.rest.response.ProcessInstanceResponse;

public final class ProcessInstanceResponseRestMapper {

  public ProcessInstanceResponse toResponse(ProcessInstanceView view) {
    if (view == null) {
      return null;
    }
    return new ProcessInstanceResponse(
        view.id(),
        view.zeebeProcessInstanceKey(),
        view.processDefinitionId(),
        view.processKey(),
        view.processVersion(),
        view.businessKey(),
        view.status(),
        view.startedByType(),
        view.startTime(),
        view.endTime());
  }
}
