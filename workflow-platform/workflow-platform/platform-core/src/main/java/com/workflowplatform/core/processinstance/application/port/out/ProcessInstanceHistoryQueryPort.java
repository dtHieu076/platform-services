package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;

public interface ProcessInstanceHistoryQueryPort {
  ProcessInstanceHistoryView history(GetProcessInstanceHistoryQuery query);
}
