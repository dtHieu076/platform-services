package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionByIdQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

public interface GetProcessDefinitionByIdUseCase {
    ProcessDefinitionDetailView execute(GetProcessDefinitionByIdQuery input);
}
