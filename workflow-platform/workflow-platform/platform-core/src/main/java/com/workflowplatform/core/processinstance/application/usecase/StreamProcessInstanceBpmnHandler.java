package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.StreamProcessInstanceBpmnUseCase;
import com.workflowplatform.core.processinstance.application.query.StreamProcessInstanceBpmnQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public final class StreamProcessInstanceBpmnHandler implements StreamProcessInstanceBpmnUseCase { public ProcessInstanceView execute(StreamProcessInstanceBpmnQuery input) { throw new UnsupportedOperationException("BPMN stream response is handled by REST adapter in phase 2"); } }
