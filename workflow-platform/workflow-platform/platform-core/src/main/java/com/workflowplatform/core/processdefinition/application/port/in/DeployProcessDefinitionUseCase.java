package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface DeployProcessDefinitionUseCase {
    ProcessDefinitionDetailView execute(DeployProcessDefinitionCommand input);
}
