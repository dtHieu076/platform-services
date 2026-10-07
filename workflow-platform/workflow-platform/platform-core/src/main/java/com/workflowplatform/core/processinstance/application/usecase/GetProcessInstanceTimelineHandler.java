package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceTimelineUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;
import java.util.Objects;

public final class GetProcessInstanceTimelineHandler implements GetProcessInstanceTimelineUseCase {

  private final ProcessInstanceTimelineQueryPort queries;

  public GetProcessInstanceTimelineHandler(ProcessInstanceTimelineQueryPort queries) {
    this.queries = Objects.requireNonNull(queries, "queries");
  }

  @Override
  public ProcessInstanceTimelineView execute(GetProcessInstanceTimelineQuery input) {
    return queries.query(Objects.requireNonNull(input, "input"));
  }
}
