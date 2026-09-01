package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.StreamProcessInstanceBpmnQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface StreamProcessInstanceBpmnUseCase {
    ProcessInstanceView execute(StreamProcessInstanceBpmnQuery input);
}
