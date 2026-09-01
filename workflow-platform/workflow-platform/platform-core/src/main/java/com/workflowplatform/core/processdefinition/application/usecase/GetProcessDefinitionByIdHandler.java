package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.GetProcessDefinitionByIdUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionByIdQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;

import java.util.Objects;

public final class GetProcessDefinitionByIdHandler implements GetProcessDefinitionByIdUseCase {

    private final ProcessDefinitionQueryPort queries;

    public GetProcessDefinitionByIdHandler(ProcessDefinitionQueryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public ProcessDefinitionDetailView execute(GetProcessDefinitionByIdQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.detail(input);
    }
}