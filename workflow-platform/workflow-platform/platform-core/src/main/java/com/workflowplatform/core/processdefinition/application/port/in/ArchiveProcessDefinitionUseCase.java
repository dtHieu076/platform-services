package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.ArchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface ArchiveProcessDefinitionUseCase {
    ProcessDefinitionDetailView execute(ArchiveProcessDefinitionCommand input);
}
