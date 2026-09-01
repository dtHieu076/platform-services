package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.LookupProcessDefinitionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.LookupProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.*;

public final class LookupProcessDefinitionsHandler implements LookupProcessDefinitionsUseCase {
    private final ProcessDefinitionQueryPort queries;
    public LookupProcessDefinitionsHandler(ProcessDefinitionQueryPort queries) { this.queries = queries; }
    public java.util.List<ProcessDefinitionLookupView> execute(LookupProcessDefinitionsQuery input) { return queries.lookup(input); }
}
