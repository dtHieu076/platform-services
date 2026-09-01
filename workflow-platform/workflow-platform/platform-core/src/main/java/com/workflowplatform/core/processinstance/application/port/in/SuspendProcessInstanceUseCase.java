package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.SuspendProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface SuspendProcessInstanceUseCase {
    ProcessInstanceView execute(SuspendProcessInstanceCommand input);
}
