package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.TerminateProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface TerminateProcessInstanceUseCase {
    ProcessInstanceView execute(TerminateProcessInstanceCommand input);
}
