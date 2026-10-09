package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceByIdUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceByIdQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProcessInstanceByIdHandler implements GetProcessInstanceByIdUseCase {
  private final ProcessInstanceQueryPort query;

  public ProcessInstanceView execute(GetProcessInstanceByIdQuery input) {
    return query.get(input);
  }
}
