package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;

public interface ListProcessInstancesUseCase {
    ProcessInstancePageView execute(ListProcessInstancesQuery input);
}
