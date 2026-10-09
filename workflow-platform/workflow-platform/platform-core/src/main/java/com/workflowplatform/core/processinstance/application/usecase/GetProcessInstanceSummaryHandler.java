package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceSummaryUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceSummaryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProcessInstanceSummaryHandler implements GetProcessInstanceSummaryUseCase {
  private final ProcessInstanceQueryPort query;

  public ProcessInstanceSummaryView execute(GetProcessInstanceSummaryQuery input) {
    return query.summary(input);
  }
}
