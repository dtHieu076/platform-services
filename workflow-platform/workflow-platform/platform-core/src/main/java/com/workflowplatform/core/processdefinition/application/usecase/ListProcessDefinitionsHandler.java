package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.ListProcessDefinitionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionPageView;

import java.util.Objects;

/**
 * Handler điều phối Use Case tra cứu danh sách Process Definition.
 */
public final class ListProcessDefinitionsHandler implements ListProcessDefinitionsUseCase {

    private final ProcessDefinitionQueryPort queries;

    public ListProcessDefinitionsHandler(ProcessDefinitionQueryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public ProcessDefinitionPageView execute(ListProcessDefinitionsQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.list(input);
    }
}