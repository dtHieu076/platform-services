package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.UpdateProcessMetadataCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface UpdateProcessMetadataUseCase {
    ProcessDefinitionDetailView execute(UpdateProcessMetadataCommand input);
}
