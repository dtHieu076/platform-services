package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionPageView;

public interface ListProcessDefinitionsUseCase {
    ProcessDefinitionPageView execute(ListProcessDefinitionsQuery input);
}
