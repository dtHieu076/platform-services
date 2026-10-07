package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;

public interface ProcessInstanceTimelineQueryPort {
  ProcessInstanceTimelineView query(GetProcessInstanceTimelineQuery query);
}
