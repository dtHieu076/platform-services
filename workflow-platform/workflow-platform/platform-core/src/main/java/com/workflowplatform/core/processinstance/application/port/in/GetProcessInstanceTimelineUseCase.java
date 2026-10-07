package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;

public interface GetProcessInstanceTimelineUseCase {
  ProcessInstanceTimelineView execute(GetProcessInstanceTimelineQuery query);
}
