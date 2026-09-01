package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.command.StartProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface StartProcessInstanceUseCase {
    ProcessInstanceView execute(StartProcessInstanceCommand input);
}
