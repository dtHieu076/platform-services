package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.LookupProcessDefinitionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionQueryPort;
import com.workflowplatform.core.processdefinition.application.query.LookupProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class LookupProcessDefinitionsHandler implements LookupProcessDefinitionsUseCase {
  private final ProcessDefinitionQueryPort queries;

  public java.util.List<ProcessDefinitionLookupView> execute(LookupProcessDefinitionsQuery input) {
    return queries.lookup(input);
  }
}
