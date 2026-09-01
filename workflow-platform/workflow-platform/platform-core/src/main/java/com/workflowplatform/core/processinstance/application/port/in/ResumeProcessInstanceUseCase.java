package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.ResumeProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface ResumeProcessInstanceUseCase {
    ProcessInstanceView execute(ResumeProcessInstanceCommand input);
}
