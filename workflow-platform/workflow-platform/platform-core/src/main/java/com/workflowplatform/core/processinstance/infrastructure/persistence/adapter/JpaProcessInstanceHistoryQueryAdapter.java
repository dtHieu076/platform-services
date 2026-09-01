package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceHistoryQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;
import java.util.List;

public final class JpaProcessInstanceHistoryQueryAdapter implements ProcessInstanceHistoryQueryPort {
  public ProcessInstanceHistoryView history(GetProcessInstanceHistoryQuery query){return new ProcessInstanceHistoryView(query.processInstanceId(), null, null, null, null, null, List.of(), List.of(), List.of(), List.of());}
}
