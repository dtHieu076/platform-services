package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;

public interface GetProcessInstanceHistoryUseCase {
    ProcessInstanceHistoryView execute(GetProcessInstanceHistoryQuery input);
}
