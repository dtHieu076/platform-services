package com.workflowplatform.core.shared.workflowengine.port;

import com.workflowplatform.core.shared.workflowengine.command.SetWorkflowVariablesCommand;

public interface WorkflowVariablePort {
    void setVariables(SetWorkflowVariablesCommand command);
}
