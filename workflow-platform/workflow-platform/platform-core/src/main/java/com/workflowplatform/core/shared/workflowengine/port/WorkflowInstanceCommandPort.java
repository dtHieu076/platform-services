package com.workflowplatform.core.shared.workflowengine.port;

import com.workflowplatform.core.shared.workflowengine.command.ModifyWorkflowInstanceCommand;
import com.workflowplatform.core.shared.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowInstanceReference;
import com.workflowplatform.core.shared.workflowengine.result.WorkflowStartResult;

/**
 * Triển khai ở {@link
 * com.workflowplatform.core.platform.workflowengine.zeebe.instance.ZeebeWorkflowInstanceAdapter}
 */
public interface WorkflowInstanceCommandPort {
    WorkflowStartResult start(StartWorkflowCommand command);

    void cancel(WorkflowInstanceReference instance);

    void modify(ModifyWorkflowInstanceCommand command);

    void setVariable(
            WorkflowInstanceReference instance,
            String variableName,
            Object value,
            Long scopeElementInstanceKey);
}
