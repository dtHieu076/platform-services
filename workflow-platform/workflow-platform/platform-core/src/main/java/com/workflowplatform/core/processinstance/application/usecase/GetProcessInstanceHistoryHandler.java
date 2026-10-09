package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceHistoryUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceHistoryQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProcessInstanceHistoryHandler implements GetProcessInstanceHistoryUseCase {
  private final ProcessInstanceHistoryQueryPort query;

  public ProcessInstanceHistoryView execute(GetProcessInstanceHistoryQuery input) {
    return query.history(input);
  }
}
