package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceByIdQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public interface GetProcessInstanceByIdUseCase {
    ProcessInstanceView execute(GetProcessInstanceByIdQuery input);
}
