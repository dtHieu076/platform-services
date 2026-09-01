package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.SuspendProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface SuspendProcessDefinitionUseCase {
    ProcessDefinitionDetailView execute(SuspendProcessDefinitionCommand input);
}
