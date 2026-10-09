package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.ListProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ListProcessInstancesHandler implements ListProcessInstancesUseCase {
  private final ProcessInstanceQueryPort query;

  public ProcessInstancePageView execute(ListProcessInstancesQuery input) {
    return query.list(input);
  }
}
