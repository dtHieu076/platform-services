package com.workflowplatform.core.processdefinition.application.port.in;

import java.util.List;

import com.workflowplatform.core.processdefinition.application.query.LookupProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionLookupView;

public interface LookupProcessDefinitionsUseCase {
    List<ProcessDefinitionLookupView> execute(LookupProcessDefinitionsQuery input);
}
