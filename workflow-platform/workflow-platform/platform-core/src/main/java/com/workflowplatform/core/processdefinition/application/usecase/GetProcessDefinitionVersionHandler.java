package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.GetProcessDefinitionVersionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionVersionQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;

import java.util.Objects;

public final class GetProcessDefinitionVersionHandler implements GetProcessDefinitionVersionUseCase {

    private final ProcessDefinitionQueryPort queries;

    public GetProcessDefinitionVersionHandler(ProcessDefinitionQueryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public ProcessDefinitionVersionView execute(GetProcessDefinitionVersionQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.version(input);
    }
}
