package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionVersionQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;

public interface GetProcessDefinitionVersionUseCase {
    ProcessDefinitionVersionView execute(GetProcessDefinitionVersionQuery input);
}
