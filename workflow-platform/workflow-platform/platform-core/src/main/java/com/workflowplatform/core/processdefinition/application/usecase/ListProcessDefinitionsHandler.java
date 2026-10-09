package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.ListProcessDefinitionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionPageView;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class ListProcessDefinitionsHandler implements ListProcessDefinitionsUseCase {

  private final ProcessDefinitionQueryPort queries;

    @Override
    public ProcessDefinitionPageView execute(ListProcessDefinitionsQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.list(input);
    }
}