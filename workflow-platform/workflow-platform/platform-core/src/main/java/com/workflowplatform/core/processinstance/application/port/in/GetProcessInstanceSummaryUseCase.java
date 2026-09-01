package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceSummaryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;

public interface GetProcessInstanceSummaryUseCase {
    ProcessInstanceSummaryView execute(GetProcessInstanceSummaryQuery input);
}
