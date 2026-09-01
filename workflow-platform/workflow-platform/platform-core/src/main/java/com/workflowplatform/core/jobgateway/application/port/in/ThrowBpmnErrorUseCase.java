package com.workflowplatform.core.jobgateway.application.port.in;

import com.workflowplatform.core.jobgateway.application.command.ThrowBpmnErrorCommand;
import com.workflowplatform.core.jobgateway.application.view.ThrowBpmnErrorView;

public interface ThrowBpmnErrorUseCase {
    ThrowBpmnErrorView execute(ThrowBpmnErrorCommand command);
}
