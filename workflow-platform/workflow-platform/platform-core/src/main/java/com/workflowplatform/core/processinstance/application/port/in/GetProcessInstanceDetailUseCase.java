package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;

public interface GetProcessInstanceDetailUseCase {
    ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery input);
}
