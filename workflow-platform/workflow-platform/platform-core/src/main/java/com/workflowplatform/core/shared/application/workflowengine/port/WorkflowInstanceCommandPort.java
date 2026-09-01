package com.workflowplatform.core.shared.application.workflowengine.port;

import com.workflowplatform.core.shared.application.workflowengine.command.ModifyWorkflowInstanceCommand;
import com.workflowplatform.core.shared.application.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowInstanceReference;
import com.workflowplatform.core.shared.application.workflowengine.result.WorkflowStartResult;

public interface WorkflowInstanceCommandPort {
    WorkflowStartResult start(StartWorkflowCommand command);
    void cancel(WorkflowInstanceReference instance);
    void modify(ModifyWorkflowInstanceCommand command);
}
