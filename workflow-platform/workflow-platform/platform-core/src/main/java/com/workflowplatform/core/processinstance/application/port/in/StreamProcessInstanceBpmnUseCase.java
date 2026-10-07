package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.StreamProcessInstanceBpmnQuery;

public interface StreamProcessInstanceBpmnUseCase {
  String execute(StreamProcessInstanceBpmnQuery input);
}
