package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.ChangeProcessOwnerCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface ChangeProcessOwnerUseCase {
    ProcessDefinitionDetailView execute(ChangeProcessOwnerCommand input);
}
