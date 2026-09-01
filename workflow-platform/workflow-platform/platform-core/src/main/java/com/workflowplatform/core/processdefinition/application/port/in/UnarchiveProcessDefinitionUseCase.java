package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.UnarchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface UnarchiveProcessDefinitionUseCase {
    ProcessDefinitionDetailView execute(UnarchiveProcessDefinitionCommand input);
}
