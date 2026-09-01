package com.workflowplatform.core.shared.application.workflowengine.port;

import com.workflowplatform.core.shared.application.workflowengine.command.SetWorkflowVariablesCommand;

public interface WorkflowVariablePort {
    void setVariables(SetWorkflowVariablesCommand command);
}
