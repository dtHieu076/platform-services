package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceTimelineUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProcessInstanceTimelineHandler implements GetProcessInstanceTimelineUseCase {

  private final ProcessInstanceTimelineQueryPort queries;

  @Override
  public ProcessInstanceTimelineView execute(GetProcessInstanceTimelineQuery input) {
    return queries.query(Objects.requireNonNull(input, "input"));
  }
}
