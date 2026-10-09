package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProcessInstanceDetailHandler implements GetProcessInstanceDetailUseCase {
  private final ProcessInstanceQueryPort query;

  public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery input) {
    return query.detail(input);
  }
}
