package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.GetProcessDefinitionByIdUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionByIdQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class GetProcessDefinitionByIdHandler implements GetProcessDefinitionByIdUseCase {

  private final ProcessDefinitionQueryPort queries;

    @Override
    public ProcessDefinitionDetailView execute(GetProcessDefinitionByIdQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.detail(input);
    }
}