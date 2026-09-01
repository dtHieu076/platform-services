package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.ActivateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface ActivateProcessDefinitionUseCase {
    ProcessDefinitionDetailView execute(ActivateProcessDefinitionCommand input);
}
