package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.GetProcessDefinitionVersionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionVersionQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class GetProcessDefinitionVersionHandler
    implements GetProcessDefinitionVersionUseCase {

  private final ProcessDefinitionQueryPort queries;

    @Override
    public ProcessDefinitionVersionView execute(GetProcessDefinitionVersionQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.version(input);
    }
}
